package com.udev.hotel.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.udev.hotel.config.constants.ReservationStatus;
import com.udev.hotel.domain.entity.Chambre;
import com.udev.hotel.domain.entity.Reservation;
import com.udev.hotel.domain.entity.ReservationServiceAdd;
import com.udev.hotel.domain.entity.ServiceAdditionnel;
import com.udev.hotel.domain.entity.User;
import com.udev.hotel.domain.repository.ChambreRepository;
import com.udev.hotel.domain.repository.FactureRepository;
import com.udev.hotel.domain.repository.ReservationRepository;
import com.udev.hotel.domain.repository.ReservationServiceAddRepository;
import com.udev.hotel.domain.repository.ServiceAdditionnelRepository;
import com.udev.hotel.domain.repository.UserRepository;
import com.udev.hotel.service.dto.ReservationResponse;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReservationService {
	
	private final ReservationRepository reservationRepository;
	private final ChambreRepository chambreRepository;
	private final UserRepository userRepository;
	private final ServiceAdditionnelRepository serviceAdditionnelRepository;
	private final ReservationServiceAddRepository reservationServiceAddRepository;
    private final FactureRepository factureRepository;
    private final FactureService invoiceService;

    static void validateDates(LocalDate arrival, LocalDate departure) {
        if (arrival == null || departure == null || arrival.isBefore(LocalDate.now()) || !departure.isAfter(arrival))
            throw new IllegalArgumentException("Invalid stay dates");
    }

	@Transactional
	public Reservation createReservation(String username, Long chambreId, List<Long> serviceIds, LocalDate dateDebut,
			LocalDate dateFin , Boolean usePoints) {
		validateDates(dateDebut, dateFin);
        if (chambreId == null) throw new IllegalArgumentException("Room required");
        Chambre chambre = chambreRepository.lockForUpdate(chambreId)
				.orElseThrow(() -> new IllegalArgumentException("La chambre spécifiée est introuvable."));

		boolean isDisponible = reservationRepository.findByChambreAndDateOverlap(chambreId, dateDebut, dateFin)
				.isEmpty();
		if (!isDisponible || chambre.getEtat() != com.udev.hotel.config.constants.EtatChambre.DISPONIBLE) {
			throw new IllegalStateException("La chambre n'est pas disponible pour les dates spécifiées.");
		}

		User user = userRepository.lockForUpdate(username)
				.orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable."));
        boolean redeem = Boolean.TRUE.equals(usePoints);
        if (redeem && user.getPointsFidelite() < 50) throw new IllegalArgumentException("Insufficient points");
        user.setPointsFidelite(user.getPointsFidelite() + 10 - (redeem ? 50 : 0));
		Reservation reservation = new Reservation();
		reservation.setUser(user);
		reservation.setChambre(chambre);
		reservation.setDateDebut(dateDebut);
		reservation.setDateFin(dateFin);
		reservation.setStatus(ReservationStatus.EN_ATTENTE);
		reservation.setUsePoints(redeem);
		Reservation savedReservation = reservationRepository.save(reservation);

		if (serviceIds != null && !serviceIds.isEmpty()) {
			List<ServiceAdditionnel> services = serviceAdditionnelRepository.findAllById(serviceIds);
			if (services.size() != serviceIds.size()) throw new IllegalArgumentException("Unknown or duplicate service");
            for (ServiceAdditionnel service : services) {
				ReservationServiceAdd reservationServiceAdd = new ReservationServiceAdd();
				reservationServiceAdd.setReservation(savedReservation);
				reservationServiceAdd.setServiceAdditionnel(service);
				savedReservation.getReservationServiceAdds().add(reservationServiceAdd);
                reservationServiceAddRepository.save(reservationServiceAdd);
			}
		}

		savedReservation.setQuotedTotal(invoiceService.quote(savedReservation));
        return savedReservation;
	}

    @Transactional
    public void cancelReservation(Long id) {
        var caller = SecurityContextHolder.getContext().getAuthentication();
        boolean admin = caller.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        cancel(id, admin ? null : caller.getName());
    }

    @Transactional
    public void cancelReservationByAdmin(Long id, String ignoredUsername) {
        cancelReservation(id);
    }

    private void cancel(Long id, String ownerEmail) {
        var booking = reservationRepository.lockForUpdate(id)
                .orElseThrow(() -> new EntityNotFoundException("Reservation not found"));
        String email = booking.getUser().getEmail();
        if (ownerEmail != null && !ownerEmail.equals(email))
            throw new org.springframework.security.access.AccessDeniedException("Reservation access denied");
        User owner = userRepository.lockForUpdate(email).orElseThrow(EntityNotFoundException::new);
        int refund = Boolean.TRUE.equals(booking.getUsePoints()) ? 50 : 0;
        int penalty = LocalDate.now().isAfter(booking.getDateDebut().minusDays(2)) ? 5 : 0;
        owner.setPointsFidelite(Math.max(0, owner.getPointsFidelite() + refund - 10 - penalty));
        factureRepository.findByReservation_Id(id).ifPresent(factureRepository::delete);
        reservationRepository.delete(booking);
    }

    public List<ReservationResponse> getAllReservations() {
        return reservationRepository.getAllReservationsWithServices().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> getReservationsByUsername(String username) {
        return reservationRepository.ReservationsByUsername(username).stream().map(this::toResponse).toList();
    }

    // Both PostgreSQL list queries project the same columns in the same order.
    private ReservationResponse toResponse(Object[] row) {
        List<String> extras = row[9] instanceof String[] values ? List.of(values) : List.of();
        return new ReservationResponse(
                ((Number) row[0]).longValue(), ((Number) row[1]).longValue(), ((Number) row[2]).intValue(),
                (String) row[3], (String) row[4], LocalDate.parse(row[5].toString()), LocalDate.parse(row[6].toString()),
                ReservationStatus.valueOf((String) row[7]), Boolean.TRUE.equals(row[8]), extras);
    }

	 public List<String> getServicesByUserEmail(String email) {
	        
		 return serviceAdditionnelRepository.findServicesByUserEmail(email);
	        		
	    }
	 
	 
	
	@Transactional
    public void validateReservation(Long reservationId) {
        Reservation reservation = reservationRepository.lockForUpdate(reservationId)
            .orElseThrow(() -> new EntityNotFoundException("Reservation not found"));

        if (reservation.getStatus() == ReservationStatus.EN_ATTENTE) {
            reservation.setStatus(ReservationStatus.CONFIRMEE);
            reservationRepository.save(reservation);
            invoiceService.genererFacture(reservationId);
        } else {
            throw new IllegalStateException("Reservation cannot be confirmed in its current status.");
        }
    }
}