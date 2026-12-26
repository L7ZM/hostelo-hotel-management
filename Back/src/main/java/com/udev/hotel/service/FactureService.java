package com.udev.hotel.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Service;

import com.udev.hotel.config.constants.PaimentStatus;
import com.udev.hotel.domain.entity.Facture;
import com.udev.hotel.domain.entity.Reservation;
import com.udev.hotel.domain.repository.FactureRepository;
import com.udev.hotel.domain.repository.ReservationRepository;
import com.udev.hotel.domain.repository.ReservationServiceAddRepository;
import com.udev.hotel.service.dto.FactureDTO;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FactureService {
	private final FactureRepository factureRepository;
	private final ReservationRepository reservationRepository;
	private final ReservationServiceAddRepository reservationServiceAddRepository;

	@org.springframework.transaction.annotation.Transactional
    public Facture genererFacture(Long reservationId) {
		Reservation reservation = reservationRepository.lockForUpdate(reservationId)
				.orElseThrow(() -> new IllegalArgumentException("Réservation introuvable."));
	
        if (reservation.getStatus() != com.udev.hotel.config.constants.ReservationStatus.CONFIRMEE
                || factureRepository.getFactureByReservationId(reservationId).isPresent())
            throw new IllegalStateException("Invoice requires a newly confirmed reservation");
        double montantTotal = (reservation.getQuotedTotal() != null ? reservation.getQuotedTotal() : quote(reservation)).doubleValue();

		Facture facture = new Facture();
		facture.setDateEmission(LocalDate.now());
		facture.setMontantTotal(montantTotal);
		facture.setEtatPaiement(PaimentStatus.NOT_PAID);
		facture.setReservation(reservation);

		return factureRepository.save(facture);
	}
	
	public FactureDTO getFactureByReservation(Long reservationId) {
        var caller = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        boolean admin = caller.getAuthorities().stream()
            .anyMatch(a -> com.udev.hotel.config.security.AuthoritiesConstants.ADMIN.equals(a.getAuthority()));
        if (!admin && !reservationRepository.existsByIdAndUser_Email(reservationId, caller.getName())) {
            throw new org.springframework.security.access.AccessDeniedException("Invoice access denied");
        }
        return factureRepository.getFactureByReservationId(reservationId)
            .orElseThrow(() -> new EntityNotFoundException("Facture not found for Reservation ID: " + reservationId));
    }

	public Facture payerFacture(Long factureId) {
		Facture facture = factureRepository.findById(factureId)
				.orElseThrow(() -> new IllegalArgumentException("Facture introuvable."));

		facture.setEtatPaiement(PaimentStatus.PAID);
		return factureRepository.save(facture);
	}

	java.math.BigDecimal quote(Reservation reservation) {
        long nights = ChronoUnit.DAYS.between(reservation.getDateDebut(), reservation.getDateFin());
        var daily = java.math.BigDecimal.valueOf(reservation.getChambre().getPrix());
        for (var extra : reservationServiceAddRepository.findByReservation(reservation)) {
            daily = daily.add(java.math.BigDecimal.valueOf(extra.getServiceAdditionnel().getPrix()));
        }
        var total = daily.multiply(java.math.BigDecimal.valueOf(nights));
        if (Boolean.TRUE.equals(reservation.getUsePoints())) total = total.multiply(new java.math.BigDecimal("0.5"));
        return total.setScale(2, java.math.RoundingMode.HALF_UP);
    }

	@org.springframework.transaction.annotation.Transactional(readOnly = true)
    public void generateFactureReport(Long factureId, HttpServletResponse response) throws Exception {
		Facture facture = factureRepository.findById(factureId)
				.orElseThrow(() -> new IllegalArgumentException("Facture introuvable."));

        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=invoice_" + factureId + ".pdf");
        InvoicePdf.write(facture, response.getOutputStream());
    }
}
