package com.udev.hotel.service;

import com.auth0.jwt.exceptions.JWTVerificationException;
import com.udev.hotel.domain.entity.User;
import java.security.SecureRandom;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class JwtServiceTest {
    private JwtService issuer() {
        var bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return new JwtService(Base64.getEncoder().encodeToString(bytes), 60_000);
    }

    @Test
    void rejectsTokensFromAnotherKeyAndReusedEmail() {
        var original = issuer();
        var guest = new User();
        guest.setEmail("guest@example.invalid");
        guest.setId(1L);
        var token = original.generateToken(guest);
        var claims = original.verify(token);
        assertThat(original.matches(claims, guest)).isTrue();
        assertThatThrownBy(() -> issuer().verify(token)).isInstanceOf(JWTVerificationException.class);
        guest.setId(2L);
        assertThat(original.matches(claims, guest)).isFalse();
    }

    @Test
    void rejectsShortKeysAtStartup() {
        assertThatThrownBy(() -> new JwtService(Base64.getEncoder().encodeToString(new byte[12]), 60000))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
