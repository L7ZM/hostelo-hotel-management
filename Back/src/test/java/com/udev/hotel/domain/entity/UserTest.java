package com.udev.hotel.domain.entity;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.udev.hotel.service.dto.UserDTO;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class UserTest {
    @Test
    void acceptsPasswordInputWithoutReturningIt() throws Exception {
        var mapper = new ObjectMapper();
        var dto = mapper.readValue("{\"password\":\"sample-input\"}", UserDTO.class);
        assertThat(dto.getPassword()).isEqualTo("sample-input");
        assertThat(mapper.writeValueAsString(dto)).doesNotContain("password", "sample-input");
        var user = new User();
        user.setPassword("sample-hash");
        assertThat(mapper.writeValueAsString(user)).doesNotContain("password", "sample-hash");
        assertThat(user.toString()).doesNotContain("sample-hash");
    }
}
