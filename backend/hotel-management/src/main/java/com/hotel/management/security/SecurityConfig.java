package com.hotel.management.security;

import com.hotel.management.dto.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Collections;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	private final ObjectMapper objectMapper;

	public SecurityConfig(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	@Bean
	public SecurityContextRepository securityContextRepository() {
		return new HttpSessionSecurityContextRepository();
	}

	@Bean
	public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
		return configuration.getAuthenticationManager();
	}

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		CsrfTokenRequestAttributeHandler csrfRequestHandler = new CsrfTokenRequestAttributeHandler();

		http
				.cors(Customizer.withDefaults())
				.csrf(csrf -> csrf
						.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
						.csrfTokenRequestHandler(csrfRequestHandler)
				)
				.sessionManagement(session -> session
						.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
						.sessionFixation(fixation -> fixation.changeSessionId())
				)
				.securityContext(context -> context
						.securityContextRepository(securityContextRepository())
				)
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
						.requestMatchers(HttpMethod.GET, "/", "/index.html", "/css/**", "/js/**", "/favicon.ico").permitAll()
						.requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/logout", "/api/auth/register").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
						.requestMatchers(HttpMethod.GET,
								"/api/rooms",
								"/api/rooms/*",
								"/api/rooms/available",
								"/api/bookings/availability"
						).permitAll()
						.requestMatchers("/api/users/**", "/api/employees/**").hasRole("ADMIN")
						.requestMatchers(HttpMethod.DELETE, "/api/rooms/**", "/api/customers/**").hasRole("ADMIN")
						.requestMatchers(HttpMethod.POST, "/api/payments/*/refund").hasRole("ADMIN")
						.requestMatchers(HttpMethod.POST, "/api/rooms", "/api/customers", "/api/payments").hasAnyRole("ADMIN", "STAFF")
						.requestMatchers(HttpMethod.PUT, "/api/rooms/**", "/api/customers/**").hasAnyRole("ADMIN", "STAFF")
						.requestMatchers(HttpMethod.GET,
								"/api/customers/**",
								"/api/bookings",
								"/api/bookings/reference/**"
						).hasAnyRole("ADMIN", "STAFF")
						.requestMatchers("/api/**").authenticated()
						.anyRequest().authenticated()
				)
				.exceptionHandling(ex -> ex
						.authenticationEntryPoint((request, response, authException) ->
								writeError(request, response, HttpStatus.UNAUTHORIZED, "Authentication required"))
						.accessDeniedHandler((request, response, accessDeniedException) ->
								writeError(request, response, HttpStatus.FORBIDDEN, "Access denied"))
				);

		return http.build();
	}

	private void writeError(
			HttpServletRequest request,
			HttpServletResponse response,
			HttpStatus status,
			String message) throws IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		ApiErrorResponse body = new ApiErrorResponse(
				LocalDateTime.now(),
				status.value(),
				status.getReasonPhrase(),
				message,
				request.getRequestURI(),
				Collections.emptyMap()
		);
		objectMapper.writeValue(response.getOutputStream(), body);
	}
}
