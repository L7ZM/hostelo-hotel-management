package com.udev.hotel.domain.repository;

import com.udev.hotel.domain.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserRepositoryTest {
    @Autowired UserRepository users;

    @Test
    void findsOnlyTheRequestedLogin() {
        var guest = new User();
        guest.setNom("Example");
        guest.setPrenom("Guest");
        guest.setEmail("guest@example.invalid");
        guest.setPassword("unused-test-value");
        users.saveAndFlush(guest);
        assertThat(users.findByEmail(guest.getEmail())).contains(guest);
        assertThat(users.findByEmail("another@example.invalid")).isEmpty();
    }
}
