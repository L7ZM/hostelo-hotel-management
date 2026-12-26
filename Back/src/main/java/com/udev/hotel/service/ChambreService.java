package com.udev.hotel.service;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.hibernate.Hibernate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.udev.hotel.config.constants.EtatChambre;
import com.udev.hotel.domain.entity.Chambre;
import com.udev.hotel.domain.repository.ChambreRepository;
import com.udev.hotel.service.dto.ChambreDTO;

@Service
public class ChambreService {

	@Autowired
	private ChambreRepository chambreRepository;


	public List<Chambre> getAllChambres() {
		return chambreRepository.findAll();
	}

	@Transactional(readOnly = true)
	public Optional<Chambre> getChambreById(Long id) {
		Optional<Chambre> chambre = chambreRepository.findByIdWithPhotos(id);
		chambre.ifPresent(c -> Hibernate.initialize(c.getPhotos()));
		return chambre;
	}

	public Chambre createChambre(List<MultipartFile> photos, Chambre chambre) throws IOException {
        validateRoom(chambre);
        chambre.setId(null);
        chambre.setPhotos(RoomPhotos.decode(photos));
		return chambreRepository.save(chambre);
	}

    private void validateRoom(Chambre room) {
        if (room == null ||
                (room.getCapacity() != null && (room.getCapacity() < 1 || room.getCapacity() > 12)) ||
                (room.getAreaSqm() != null && (room.getAreaSqm() < 1 || room.getAreaSqm() > 9999)) ||
                (room.getBed() != null && room.getBed().length() > 100) ||
                (room.getRoomView() != null && room.getRoomView().length() > 100) ||
                (room.getAmenities() != null && room.getAmenities().length() > 255) || room.getDescription() == null || room.getDescription().length() > 255
                || room.getNumeroChambre() < 1 || room.getEtat() == null || room.getType() == null
                || !Double.isFinite(room.getPrix()) || room.getPrix() <= 0) {
            throw new IllegalArgumentException("Invalid room");
        }
    }

	@Transactional
    public Chambre updateChambre(Long id, Chambre chambre, List<MultipartFile> photos) {
		validateRoom(chambre);
        return chambreRepository.findById(id).map(existingChambre -> {
			existingChambre.setNumeroChambre(chambre.getNumeroChambre());
			existingChambre.setType(chambre.getType());
			existingChambre.setPrix(chambre.getPrix());
			existingChambre.setDescription(chambre.getDescription());

            existingChambre.setCapacity(chambre.getCapacity());
            existingChambre.setAreaSqm(chambre.getAreaSqm());
            existingChambre.setBed(chambre.getBed());
            existingChambre.setRoomView(chambre.getRoomView());
            existingChambre.setAmenities(chambre.getAmenities());
            existingChambre.setEtat(chambre.getEtat());
            if (photos != null && !photos.isEmpty()) existingChambre.setPhotos(RoomPhotos.decode(photos));
			return chambreRepository.save(existingChambre);
		}).orElseThrow(() -> new RuntimeException("Chambre not found with id " + id));
	}

	public void deleteChambre(Long id) {
		chambreRepository.deleteById(id);
	}

	@Transactional(readOnly = true)
    public List<Chambre> getAvailableChambres() {
		return chambreRepository.findByEtat(EtatChambre.DISPONIBLE);
	}

	@Transactional(readOnly = true)
    public List<Chambre> getAvailableChambres(LocalDate dateStart, LocalDate dateFin) {
		ReservationService.validateDates(dateStart, dateFin);
        return chambreRepository.findAvailableRooms(dateStart, dateFin);
	}

}
