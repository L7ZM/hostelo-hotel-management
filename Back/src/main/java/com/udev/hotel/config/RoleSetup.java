package com.udev.hotel.config;

import com.udev.hotel.config.security.AuthoritiesConstants;
import com.udev.hotel.domain.entity.Role;
import com.udev.hotel.domain.repository.RoleRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class RoleSetup {
    @Bean
    @org.springframework.core.annotation.Order(0)
    ApplicationRunner initializeRoles(RoleRepository roles) {
        return args -> {
            for (String name : new String[]{AuthoritiesConstants.USER, AuthoritiesConstants.ADMIN}) {
                if (!roles.existsById(name)) roles.save(new Role(name));
            }
        };
    }
}
