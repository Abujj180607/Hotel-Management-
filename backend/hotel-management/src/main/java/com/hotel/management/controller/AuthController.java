package com.hotel.management.controller;

import com.hotel.management.dto.ApiErrorResponse;
import com.hotel.management.dto.AuthUserResponse;
import com.hotel.management.dto.LoginRequest;
import com.hotel.management.entity.User;
import com.hotel.management.repository.UserRepository;
import com.hotel.management.security.LoginAttemptService;
import com.hotel.management.security.OwnershipService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthenticationManager authenticationManager;
	private final SecurityContextRepository securityContextRepository;
	private final UserRepository userRepository;
	private final LoginAttemptService loginAttemptService;
	private final OwnershipService ownershipService;

	public AuthController(
			AuthenticationManager authenticationManager,
			SecurityContextRepository securityContextRepository,
			UserRepository userRepository,
			LoginAttemptService loginAttemptService,
			OwnershipService ownershipService) {
		this.authenticationManager = authenticationManager;
		this.securityContextRepository = securityContextRepository;
		this.userRepository = userRepository;
		this.loginAttemptService = loginAttemptService;
		this.ownershipService = ownershipService;
	}

	@GetMapping("/csrf")
	public ResponseEntity<Map<String, String>> csrf(CsrfToken csrfToken) {
		return ResponseEntity.ok(Map.of(
				"token", csrfToken.getToken(),
				"headerName", csrfToken.getHeaderName(),
				"parameterName", csrfToken.getParameterName()
		));
	}

	@PostMapping("/login")
	public ResponseEntity<?> login(
			@Valid @RequestBody LoginRequest loginRequest,
			HttpServletRequest request,
			HttpServletResponse response) {
		String username = loginRequest.getUsername().trim();

		if (loginAttemptService.isBlocked(username)) {
			return errorResponse(
					HttpStatus.TOO_MANY_REQUESTS,
					"Too many failed login attempts. Please try again later.",
					request.getRequestURI()
			);
		}

		try {
			Authentication authentication = authenticationManager.authenticate(
					new UsernamePasswordAuthenticationToken(username, loginRequest.getPassword())
			);

			HttpSession existingSession = request.getSession(false);
			if (existingSession != null) {
				request.changeSessionId();
			} else {
				request.getSession(true);
			}

			SecurityContext context = SecurityContextHolder.createEmptyContext();
			context.setAuthentication(authentication);
			SecurityContextHolder.setContext(context);
			securityContextRepository.saveContext(context, request, response);

			loginAttemptService.recordSuccess(username);

			User user = userRepository.findByUsername(authentication.getName())
					.orElseThrow(() -> new IllegalStateException("Authenticated user not found"));
			Long customerId = ownershipService.resolveCurrentCustomerIdOrNull();
			return ResponseEntity.ok(new AuthUserResponse(user.getId(), user.getUsername(), user.getRole(), customerId));
		} catch (AuthenticationException ex) {
			loginAttemptService.recordFailure(username);
			return errorResponse(
					HttpStatus.UNAUTHORIZED,
					"Invalid username or password",
					request.getRequestURI()
			);
		}
	}

	@PostMapping("/logout")
	public ResponseEntity<Map<String, String>> logout(
			HttpServletRequest request,
			HttpServletResponse response) {
		HttpSession session = request.getSession(false);
		if (session != null) {
			session.invalidate();
		}
		SecurityContextHolder.clearContext();

		Cookie cookie = new Cookie("JSESSIONID", "");
		cookie.setPath("/");
		cookie.setHttpOnly(true);
		cookie.setMaxAge(0);
		response.addCookie(cookie);

		return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
	}

	@GetMapping("/me")
	public ResponseEntity<?> me(HttpServletRequest request) {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null
				|| !authentication.isAuthenticated()
				|| authentication instanceof AnonymousAuthenticationToken) {
			return errorResponse(HttpStatus.UNAUTHORIZED, "Not authenticated", request.getRequestURI());
		}

		User user = userRepository.findByUsername(authentication.getName()).orElse(null);
		if (user == null || !user.isEnabled()) {
			return errorResponse(HttpStatus.UNAUTHORIZED, "Not authenticated", request.getRequestURI());
		}

		Long customerId = ownershipService.resolveCurrentCustomerIdOrNull();
		return ResponseEntity.ok(new AuthUserResponse(user.getId(), user.getUsername(), user.getRole(), customerId));
	}

	private ResponseEntity<ApiErrorResponse> errorResponse(HttpStatus status, String message, String path) {
		ApiErrorResponse body = new ApiErrorResponse(
				LocalDateTime.now(),
				status.value(),
				status.getReasonPhrase(),
				message,
				path,
				Collections.emptyMap()
		);
		return ResponseEntity.status(status).body(body);
	}
}
