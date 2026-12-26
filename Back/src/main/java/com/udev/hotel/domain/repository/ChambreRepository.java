package com.udev.hotel.domain.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.udev.hotel.config.constants.EtatChambre;
import com.udev.hotel.config.constants.TypeChambre;
import com.udev.hotel.domain.entity.Chambre;
import com.udev.hotel.service.dto.ChambreDTO;

public interface ChambreRepository extends JpaRepository<Chambre, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Chambre e where e.id = :value")
    java.util.Optional<Chambre> lockForUpdate(@Param("value") Long value);

	List<Chambre> findByType(TypeChambre type);

	List<Chambre> findByEtat(EtatChambre etat);

	@Query(value = "SELECT cp.photo_data " + "FROM chambre_photos cp " + "JOIN chambre c ON c.id = cp.chambre_id "
			+ "WHERE c.numero_chambre = :numC", nativeQuery = true)
	List<byte[]> findPhotosByChambreId(@Param("numC") Long numC);

	@Query("SELECT c FROM Chambre c LEFT JOIN FETCH c.photos WHERE c.id = :id")
	Optional<Chambre> findByIdWithPhotos(@Param("id") Long id);

	@Query("""
			    SELECT c
			    FROM Chambre c
			    WHERE c.etat = 'DISPONIBLE' AND c.id NOT IN (
			        SELECT r.chambre.id
			        FROM Reservation r
			        WHERE r.dateDebut < :dateFin AND r.dateFin > :dateStart
			    )
			""")
	List<Chambre> findAvailableRooms(@Param("dateStart") LocalDate dateStart, @Param("dateFin") LocalDate dateFin);
	
	@Query("SELECT c FROM Chambre c where c.etat = 'DISPONIBLE' ")
	List<Chambre> getAllDisponibleRooms();
}