package com.udev.hotel.config;

import com.udev.hotel.config.constants.EtatChambre;
import com.udev.hotel.config.constants.TypeChambre;
import com.udev.hotel.config.security.AuthoritiesConstants;
import com.udev.hotel.domain.entity.Chambre;
import com.udev.hotel.domain.entity.ServiceAdditionnel;
import com.udev.hotel.domain.entity.User;
import com.udev.hotel.domain.repository.ChambreRepository;
import com.udev.hotel.domain.repository.FactureRepository;
import com.udev.hotel.domain.repository.RoleRepository;
import com.udev.hotel.domain.repository.ServiceAdditionnelRepository;
import com.udev.hotel.domain.repository.UserRepository;
import com.udev.hotel.service.FactureService;
import com.udev.hotel.service.ReservationService;
import com.udev.hotel.service.UserService;
import com.udev.hotel.service.dto.UserDTO;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("demo-hosting")
@ConditionalOnProperty(name = "demo.seed.enabled", havingValue = "true")
@Order(100)
@RequiredArgsConstructor
public class HostedDemoSeed implements ApplicationRunner {
    private static final String STAFF_EMAIL = "staff@example.invalid";
    private static final String GUEST_EMAIL = "guest-demo@example.invalid";

    private final JdbcTemplate database;
    private final UserService accounts;
    private final UserRepository users;
    private final RoleRepository roles;
    private final ChambreRepository rooms;
    private final ServiceAdditionnelRepository extras;
    private final ReservationService bookings;
    private final FactureRepository invoices;
    private final FactureService payments;
    private final org.springframework.core.env.Environment environment;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void run(ApplicationArguments arguments) throws IOException {
        database.execute("CREATE TABLE IF NOT EXISTS hostelo_demo_seed (version integer PRIMARY KEY)");
        database.execute("LOCK TABLE hostelo_demo_seed IN EXCLUSIVE MODE");
        if (Boolean.TRUE.equals(database.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM hostelo_demo_seed WHERE version = 1)", Boolean.class))) return;

        if (users.count() != 0 || rooms.count() != 0 || extras.count() != 0)
            throw new IllegalStateException("Demo seed requires an empty Hostelo database");

        String adminPassword = password("DEMO_ADMIN_PASSWORD");
        String guestPassword = password("DEMO_GUEST_PASSWORD");
        if (adminPassword.equals(guestPassword))
            throw new IllegalStateException("Use different passwords for staff and guest accounts");

        User staff = account(STAFF_EMAIL, "Camille", "Demo", adminPassword);
        staff.getRoles().add(roles.findById(AuthoritiesConstants.ADMIN).orElseThrow());
        account(GUEST_EMAIL, "Demo", "Guest", guestPassword);
        account("salma-demo@example.invalid", "Salma", "Demo", UUID.randomUUID().toString());
        account("leo-demo@example.invalid", "Leo", "Demo", UUID.randomUUID().toString());

        Chambre single = room(101, TypeChambre.SINGLE, 390, 1, 26, "Queen bed", "Courtyard",
                "Quiet room with a writing desk.", "Wi-Fi, Writing desk, Rain shower", "single.jpg");
        Chambre doubleRoom = room(204, TypeChambre.DOUBLE, 680, 2, 38, "Double bed", "City skyline",
                "Double room with a reading corner.", "Wi-Fi, Reading corner, Rain shower", "double.jpg");
        Chambre suite = room(305, TypeChambre.DELUXE, 960, 3, 68, "King bed and sofa bed", "Garden",
                "Suite with a private lounge and garden terrace.", "Wi-Fi, Terrace, Bathtub", "suite.jpg");

        var parking = extras.save(new ServiceAdditionnel(null, "Parking", "Covered parking", 50));
        var spa = extras.save(new ServiceAdditionnel(null, "Spa access", "Access to the relaxation rooms", 120));
        var transfer = extras.save(new ServiceAdditionnel(null, "Airport transfer", "Private transfer", 180));

        LocalDate today = LocalDate.now();
        var paid = bookings.createReservation(GUEST_EMAIL, single.getId(), List.of(parking.getId()),
                today.plusDays(3), today.plusDays(5), false);
        bookings.validateReservation(paid.getId());
        payments.payerFacture(invoices.findByReservation_Id(paid.getId()).orElseThrow().getId());
        var unpaid = bookings.createReservation(GUEST_EMAIL, doubleRoom.getId(), List.of(spa.getId()),
                today.plusDays(10), today.plusDays(13), false);
        bookings.validateReservation(unpaid.getId());
        bookings.createReservation(GUEST_EMAIL, suite.getId(), List.of(transfer.getId()),
                today.plusDays(17), today.plusDays(19), false);

        database.update("INSERT INTO hostelo_demo_seed (version) VALUES (1)");
    }

    private String password(String name) {
        String value = environment.getProperty(name, "");
        if (value.isBlank() || value.length() < 12 || value.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new IllegalStateException(name + " must contain 12–72 characters and at most 72 UTF-8 bytes");
        return value;
    }

    private User account(String email, String firstName, String lastName, String password) {
        var user = new UserDTO();
        user.setEmail(email);
        user.setPrenom(firstName);
        user.setNom(lastName);
        user.setAdresse("18 Example Lane");
        user.setDateNaissance(LocalDate.of(1991, 5, 18));
        return accounts.registerUser(user, password);
    }

    private Chambre room(int number, TypeChambre type, int rate, int capacity, int area,
            String bed, String view, String description, String amenities, String photo) throws IOException {
        byte[] bytes = new ClassPathResource("showcase/" + photo).getContentAsByteArray();
        var room = new Chambre(number, EtatChambre.DISPONIBLE, type, rate, description,
                new ArrayList<>(List.of(bytes)));
        room.setCapacity(capacity);
        room.setAreaSqm(area);
        room.setBed(bed);
        room.setRoomView(view);
        room.setAmenities(amenities);
        return rooms.save(room);
    }
}
