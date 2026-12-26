package com.udev.hotel.controller;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.udev.hotel.config.security.AuthoritiesConstants;
import com.udev.hotel.domain.entity.Chambre;
import com.udev.hotel.service.ChambreService;
import com.udev.hotel.service.dto.ChambreDTO;


@RestController
@RequestMapping("/api/chambres")
public class ChambreController {

	private final Logger log = LoggerFactory.getLogger(ChambreService.class);

    @Autowired
    private ChambreService chambreService;

    @GetMapping
    public ResponseEntity<List<Chambre>> getAllChambres() {
        List<Chambre> chambres = chambreService.getAllChambres();
        return new ResponseEntity<>(chambres, HttpStatus.OK);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ChambreDTO> getChambreById(@PathVariable Long id) {
        return chambreService.getChambreById(id)
                .map(chambre -> new ResponseEntity<>(new ChambreDTO(chambre), HttpStatus.OK))
                .orElse(new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Secured(AuthoritiesConstants.ADMIN)
    public ResponseEntity<Chambre> createChambre(@RequestPart("chambre") String chambreJson,
            @RequestPart("photo")  List<MultipartFile> photos) {
    	 try {
             ObjectMapper objectMapper = new ObjectMapper();
             Chambre chambre = objectMapper.readValue(chambreJson, Chambre.class);

             Chambre savedChambre = chambreService.createChambre(photos, chambre);
             return ResponseEntity.status(HttpStatus.CREATED).body(savedChambre);
         } catch (IllegalArgumentException e) {
             log.error("Validation error: {}", e.getMessage());
             return ResponseEntity.badRequest().body(null);
         } catch (IOException e) {
             return ResponseEntity.badRequest().build();
         }
    }
    
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Secured(AuthoritiesConstants.ADMIN)
    public ResponseEntity<Chambre> updateChambre(@PathVariable Long id,
                                                 @RequestPart("chambre") String chambreJson,
                                                 @RequestPart(value = "photo", required = false) List<MultipartFile> photos) {
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            Chambre chambre = objectMapper.readValue(chambreJson, Chambre.class);

            Chambre updatedChambre = chambreService.updateChambre(id, chambre, photos);

            return new ResponseEntity<>(updatedChambre, HttpStatus.OK);

        } catch (IOException e) {
            log.error("Error processing JSON: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (RuntimeException e) {
            log.error("Error updating chambre: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }


    @DeleteMapping("/{id}")
    @Secured(AuthoritiesConstants.ADMIN)
    public ResponseEntity<Void> deleteChambre(@PathVariable Long id) {
        chambreService.deleteChambre(id);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    @GetMapping("/disponibles")
    public ResponseEntity<List<Chambre>> getAvailableChambres() {
        List<Chambre> chambres = chambreService.getAvailableChambres();
        return new ResponseEntity<>(chambres, HttpStatus.OK);
    }
    
    @GetMapping("/available")
    public ResponseEntity<List<Chambre>> getAvailableChambres(
        @RequestParam("dateStart") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateStart,
        @RequestParam("dateFin") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFin
    ) {
        List<Chambre> chambres = chambreService.getAvailableChambres(dateStart, dateFin);
        return new ResponseEntity<>(chambres, HttpStatus.OK);
    }
    
}