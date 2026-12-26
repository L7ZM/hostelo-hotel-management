package com.udev.hotel;

import tools.jackson.databind.ObjectMapper;
import com.udev.hotel.config.constants.*;
import com.udev.hotel.domain.entity.*;
import com.udev.hotel.domain.repository.*;
import com.udev.hotel.service.ReservationService;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class BookingFlowTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired ChambreRepository rooms;
    @Autowired ServiceAdditionnelRepository extras;
    @Autowired UserRepository users;
    @Autowired ReservationRepository bookings;
    @Autowired ReservationService service;

    private final LocalDate arrival = LocalDate.now().plusDays(10);
    private final LocalDate departure = arrival.plusDays(2);

    private Chambre room() {
        return rooms.saveAndFlush(new Chambre(721, EtatChambre.DISPONIBLE, TypeChambre.DOUBLE,
                125.25, "Test room", new ArrayList<>()));
    }

    private String signup(String email) throws Exception {
        String request = mapper.writeValueAsString(Map.of("email", email, "prenom", "Demo", "nom", "Guest",
                "password", UUID.randomUUID().toString()));
        mvc.perform(post("/auth/signup").contentType("application/json").content(request))
                .andExpect(status().isOk()).andExpect(jsonPath("$.password").doesNotExist());
        var result = mvc.perform(post("/auth/login").contentType("application/json").content(request))
                .andExpect(status().isOk()).andReturn();
        return "Bearer " + mapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    @Transactional
    void guestsBookStaffConfirmAndOnlyOwnerCanReadAndCancel() throws Exception {
        var guest = signup("owner@example.invalid");
        var other = signup("other@example.invalid");
        var room = room();
        var breakfast = extras.saveAndFlush(new ServiceAdditionnel(null, "Test breakfast", "Daily", 12.50));
        var data = new HashMap<String,Object>();
        data.put("chambreId", room.getId());
        data.put("dateDebut", arrival);
        data.put("dateFin", departure);
        data.put("serviceIds", List.of(breakfast.getId()));
        String body = mapper.writeValueAsString(data);
        var result = mvc.perform(post("/api/reservations").header("Authorization", guest)
                .contentType("application/json").content(body)).andExpect(status().isCreated()).andReturn();
        long id = mapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
        assertThat(rooms.findAvailableRooms(arrival, departure)).doesNotContain(room);
        assertThat(rooms.findAvailableRooms(departure, departure.plusDays(1))).contains(room);
        mvc.perform(get("/api/reservations/myBooking").header("Authorization", guest))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));
        room.setPrix(999.00);
        rooms.saveAndFlush(room);
        mvc.perform(put("/api/reservations/" + id + "/validate")
                .with(SecurityMockMvcRequestPostProcessors.user("staff").roles("ADMIN"))).andExpect(status().isOk());
        String invoice = "/api/factures/reservation/" + id;
        mvc.perform(get(invoice).header("Authorization", other)).andExpect(status().isForbidden());
        var details = mvc.perform(get(invoice).header("Authorization", guest)).andExpect(status().isOk())
                .andExpect(jsonPath("$.montantTotal").value(275.50)).andReturn();
        var invoiceId = mapper.readTree(details.getResponse().getContentAsString()).get("id").asLong();
        String path = "/api/factures/" + invoiceId + "/report";
        mvc.perform(get(path).header("Authorization", other)).andExpect(status().isForbidden());
        var pdf = mvc.perform(get(path).with(SecurityMockMvcRequestPostProcessors.user("staff").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(content().contentType("application/pdf"))
                .andReturn().getResponse().getContentAsByteArray();
        try (var document = org.apache.pdfbox.Loader.loadPDF(pdf)) {
            assertThat(new org.apache.pdfbox.text.PDFTextStripper().getText(document)).contains("275.50 MAD");
        }
        mvc.perform(delete("/api/reservations/" + id).header("Authorization", guest)).andExpect(status().isOk());
        assertThat(bookings.findById(id)).isEmpty();
        assertThat(users.findByEmail("owner@example.invalid").orElseThrow().getPointsFidelite()).isZero();
    }

    @Test
    @Transactional
    void profileChangeKeepsSessionBoundToAccount() throws Exception {
        String token = signup("before@example.invalid");
        var body = mapper.writeValueAsString(Map.of("email", "After@example.invalid", "prenom", "Alex"));
        mvc.perform(put("/api/user/update").header("Authorization", token)
                .contentType("application/json").content(body)).andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist());
        users.flush(); // Simulate the commit between separate HTTP requests.
        signup("before@example.invalid");
        mvc.perform(get("/api/user/me").header("Authorization", token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("after@example.invalid"))
                .andExpect(jsonPath("$.prenom").value("Alex"));
    }

    @Test
    @Transactional
    void passwordChangeInvalidatesPreviousSession() throws Exception {
        String token = signup("change@example.invalid");
        var body = mapper.writeValueAsString(Map.of("password", UUID.randomUUID().toString()));
        mvc.perform(put("/api/user/update").header("Authorization", token)
                .contentType("application/json").content(body)).andExpect(status().isOk());
        mvc.perform(get("/api/user/me").header("Authorization", token)).andExpect(status().isUnauthorized());
    }

    @Test
    @Transactional
    void invalidDatesAndInsufficientPointsLeaveNoBooking() throws Exception {
        String email = "dates@example.invalid";
        signup(email);
        var id = room().getId();
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> service.createReservation(email, id, List.of(), arrival, arrival, false));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> service.createReservation(email, id, List.of(), arrival, departure, true));
        assertThat(bookings.findByChambreAndDateOverlap(id, arrival, departure)).isEmpty();
        assertThat(users.findByEmail(email).orElseThrow().getPointsFidelite()).isZero();
    }

    @Test
    @Transactional
    void redemptionDiscountsTheStayAndLateCancellationReversesTheReward() throws Exception {
        String email = "points@example.invalid";
        var guest = signup(email);
        var owner = users.findByEmail(email).orElseThrow();
        owner.setPointsFidelite(50);
        users.saveAndFlush(owner);
        var today = LocalDate.now();
        var booking = service.createReservation(email, room().getId(), List.of(), today, today.plusDays(1), true);
        assertThat(booking.getQuotedTotal()).isEqualByComparingTo("62.63");
        assertThat(owner.getPointsFidelite()).isEqualTo(10);
        mvc.perform(delete("/api/reservations/" + booking.getId()).header("Authorization", guest))
                .andExpect(status().isOk());
        assertThat(owner.getPointsFidelite()).isEqualTo(45);
    }

    @Test
    void searchLoadsPostgresPhotosWithoutAnOuterTestTransaction() throws Exception {
        var room = room();
        try {
            room.setPhotos(new ArrayList<>(List.of(new byte[]{1,2,3})));
            rooms.saveAndFlush(room);
            mvc.perform(get("/api/chambres/available").param("dateStart", arrival.toString())
                    .param("dateFin", departure.toString())).andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].photos[*]", org.hamcrest.Matchers.hasItem("AQID")));
        } finally {
            rooms.deleteById(room.getId());
        }
    }

    @Test
    void onlyOneConcurrentRequestCanBookRoom() throws Exception {
        var room = room();
        String email = UUID.randomUUID().toString().substring(0, 12) + "@example.invalid";
        signup(email);
        var barrier = new CyclicBarrier(2);
        Callable<Boolean> book = () -> {
            barrier.await(10, TimeUnit.SECONDS);
            try {
                service.createReservation(email, room.getId(), List.of(), arrival, departure, false);
                return true;
            } catch (IllegalStateException conflict) {
                return false;
            }
        };
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(book);
            var second = pool.submit(book);
            assertThat(List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(true, false);
            assertThat(bookings.findByChambreAndDateOverlap(room.getId(), arrival, departure)).hasSize(1);
        } finally {
            bookings.deleteAll(bookings.findByChambreAndDateOverlap(room.getId(), arrival, departure));
            rooms.delete(room);
            users.delete(users.findByEmail(email).orElseThrow());
        }
    }
}
