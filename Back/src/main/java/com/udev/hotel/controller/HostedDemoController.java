package com.udev.hotel.controller;

import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.dao.DataAccessException;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Profile("demo-hosting")
@RestController
public class HostedDemoController {
    private final ApplicationAvailability availability;
    private final JdbcTemplate database;

    public HostedDemoController(ApplicationAvailability availability, JdbcTemplate database) {
        this.availability = availability;
        this.database = database;
    }

    @GetMapping({"/", "/index.html", "/about", "/tour", "/contact", "/book", "/login",
            "/register", "/profile", "/myBookings", "/ManageBooking", "/rooms", "/customers", "/services"})
    public ResponseEntity<Resource> angularPage() {
        return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).cacheControl(CacheControl.noStore())
                .body(new ClassPathResource("static/index.html"));
    }

    @GetMapping("/healthz")
    public ResponseEntity<Void> health() {
        if (availability.getReadinessState() != ReadinessState.ACCEPTING_TRAFFIC)
            return ResponseEntity.status(503).build();
        try {
            database.queryForObject("SELECT 1", Integer.class);
            return ResponseEntity.ok().build();
        } catch (DataAccessException unavailable) {
            return ResponseEntity.status(503).build();
        }
    }
}
