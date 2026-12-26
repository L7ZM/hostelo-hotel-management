package com.udev.hotel.config;

import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import com.udev.hotel.config.security.AuthoritiesConstants;
import com.udev.hotel.config.security.jwt.JwtAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(securedEnabled = true)
public class SecurityConfig {

	private final AuthenticationProvider authenticationProvider;
	private final JwtAuthenticationFilter jwtAuthenticationFilter;

	public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter,
			AuthenticationProvider authenticationProvider) {
		this.authenticationProvider = authenticationProvider;
		this.jwtAuthenticationFilter = jwtAuthenticationFilter;
	}

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

		http.csrf(csrf -> csrf.disable())
			.cors(Customizer.withDefaults())
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.exceptionHandling(errors -> errors.authenticationEntryPoint((request, response, ex) -> response.setStatus(401)))
			.authorizeHttpRequests(auth -> auth
                .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.GET, "/", "/index.html", "/about", "/tour", "/contact",
                        "/book", "/login", "/register", "/profile", "/myBookings", "/ManageBooking",
                        "/rooms", "/customers", "/services", "/healthz", "/assets/**", "/media/**",
                        "/*.js", "/*.css", "/favicon.ico", "/3rdpartylicenses.txt", "/prerendered-routes.json")
                    .permitAll()
				.requestMatchers(HttpMethod.POST, "/auth/signup", "/auth/login").permitAll()
				.requestMatchers(HttpMethod.GET, "/api/chambres", "/api/chambres/*").permitAll()
				.requestMatchers(HttpMethod.GET, "/api/user/serviceAdditionnel", "/api/user/me").hasAnyAuthority(AuthoritiesConstants.USER, AuthoritiesConstants.ADMIN)
                .requestMatchers(HttpMethod.PUT, "/api/user/update").hasAnyAuthority(AuthoritiesConstants.USER, AuthoritiesConstants.ADMIN)
                .requestMatchers("/api/user/**").hasAuthority(AuthoritiesConstants.USER)
				.requestMatchers(HttpMethod.GET, "/api/factures/reservation/*", "/api/reservations/myBooking",
					"/api/reservations/serviceAdd").hasAnyAuthority(AuthoritiesConstants.USER, AuthoritiesConstants.ADMIN)
				.requestMatchers(HttpMethod.POST, "/api/reservations").hasAnyAuthority(AuthoritiesConstants.USER, AuthoritiesConstants.ADMIN)
				.requestMatchers(HttpMethod.DELETE, "/api/reservations/*").hasAnyAuthority(AuthoritiesConstants.USER, AuthoritiesConstants.ADMIN)
				.requestMatchers("/api/admin/**", "/api/chambres/**", "/api/reservations/**", "/api/factures/**",
					"/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/swagger-resources/**", "/webjars/**")
					.hasAuthority(AuthoritiesConstants.ADMIN)
				.anyRequest().denyAll())
			.authenticationProvider(authenticationProvider)
			.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
		return http.build();
	}
}
