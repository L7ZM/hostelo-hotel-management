package com.udev.hotel;

import com.udev.hotel.config.SecurityConfig;
import com.udev.hotel.controller.ChambreController;
import com.udev.hotel.service.ChambreService;
import com.udev.hotel.service.JwtService;
import com.auth0.jwt.exceptions.JWTVerificationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChambreController.class)
@Import(SecurityConfig.class)
class AccessPolicyTest {
    @Autowired MockMvc mvc;
    @MockitoBean AuthenticationProvider provider;
    @MockitoBean UserDetailsService users;
    @MockitoBean com.udev.hotel.domain.repository.UserRepository accounts;
    @MockitoBean JwtService jwt;
    @MockitoBean ChambreService rooms;

    @Test
    void guestsCanBrowseButCannotWrite() throws Exception {
        mvc.perform(get("/api/chambres")).andExpect(status().isOk());
        mvc.perform(delete("/api/chambres/1")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/chambres")).andExpect(status().isUnauthorized());
    }

    @Test
    void malformedBearerReturnsUnauthorized() throws Exception {
        when(jwt.verify("bad")).thenThrow(new JWTVerificationException("invalid"));
        mvc.perform(get("/api/chambres").header("Authorization", "Bearer bad"))
            .andExpect(status().isUnauthorized());
        verifyNoInteractions(rooms);
    }

    @Test
    @WithMockUser
    void customerCannotManageHotel() throws Exception {
        mvc.perform(delete("/api/chambres/1")).andExpect(status().isForbidden());
        mvc.perform(put("/api/chambres/1")).andExpect(status().isForbidden());
        mvc.perform(get("/api/reservations")).andExpect(status().isForbidden());
        mvc.perform(put("/api/reservations/1/validate")).andExpect(status().isForbidden());
        mvc.perform(delete("/api/reservations/1/guest")).andExpect(status().isForbidden());
        mvc.perform(post("/api/factures/payer/1")).andExpect(status().isForbidden());
        verifyNoInteractions(rooms);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCanDeleteRoom() throws Exception {
        mvc.perform(delete("/api/chambres/1")).andExpect(status().is2xxSuccessful());
    }
}
