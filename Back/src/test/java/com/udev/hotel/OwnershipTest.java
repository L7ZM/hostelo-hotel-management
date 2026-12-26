package com.udev.hotel;

import com.udev.hotel.domain.entity.Reservation;
import com.udev.hotel.domain.entity.User;
import com.udev.hotel.domain.repository.*;
import com.udev.hotel.service.FactureService;
import com.udev.hotel.service.ReservationService;
import java.util.Optional;
import org.junit.jupiter.api.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class OwnershipTest {
    private final ReservationRepository bookings = mock(ReservationRepository.class);
    private final FactureRepository invoices = mock(FactureRepository.class);
    private final UserRepository users = mock(UserRepository.class);

    @BeforeEach
    void login() {
        SecurityContextHolder.getContext().setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated("guest", null, java.util.List.of()));
    }

    @AfterEach
    void logout() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rejectsCancellationBeforeChangingPointsOrDeleting() {
        var guest = new User();
        guest.setId(1L);
        var owner = new User();
        owner.setId(2L);
        owner.setEmail("other");
        var booking = new Reservation();
        booking.setUser(owner);
        when(users.findByEmail("guest")).thenReturn(Optional.of(guest));
        when(bookings.lockForUpdate(3L)).thenReturn(Optional.of(booking));
        var service = new ReservationService(bookings, null, users, null, null, invoices, null);
        assertThrows(AccessDeniedException.class, () -> service.cancelReservation(3L));
        verify(bookings, never()).delete(any());
        verify(users, never()).save(any());
    }

    @Test
    void rejectsForeignInvoiceBeforeFetchingDetails() {
        var service = new FactureService(invoices, bookings, null);
        assertThrows(AccessDeniedException.class, () -> service.getFactureByReservation(3L));
        verify(bookings).existsByIdAndUser_Email(3L, "guest");
        verifyNoInteractions(invoices);
    }
}
