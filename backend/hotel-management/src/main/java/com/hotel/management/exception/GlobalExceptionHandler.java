package com.hotel.management.exception;

import com.hotel.management.dto.ApiErrorResponse;
import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<ApiErrorResponse> handleResourceNotFound(
			ResourceNotFoundException ex,
			HttpServletRequest request) {
		return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request, Collections.emptyMap());
	}

	@ExceptionHandler({DuplicateResourceException.class, RoomNotAvailableException.class})
	public ResponseEntity<ApiErrorResponse> handleConflictExceptions(
			HotelManagementException ex,
			HttpServletRequest request) {
		return buildResponse(HttpStatus.CONFLICT, ex.getMessage(), request, Collections.emptyMap());
	}

	@ExceptionHandler({
			ObjectOptimisticLockingFailureException.class,
			OptimisticLockException.class,
			DataIntegrityViolationException.class
	})
	public ResponseEntity<ApiErrorResponse> handleConcurrencyOrConstraintConflict(
			Exception ex,
			HttpServletRequest request) {
		String message = ex instanceof DataIntegrityViolationException
				? "Database constraint violation or duplicate record"
				: "The resource was modified concurrently; please retry";
		return buildResponse(HttpStatus.CONFLICT, message, request, Collections.emptyMap());
	}

	@ExceptionHandler({
			ValidationException.class,
			InvalidBookingException.class,
			InvalidPaymentException.class,
			IllegalArgumentException.class
	})
	public ResponseEntity<ApiErrorResponse> handleBadRequestExceptions(
			RuntimeException ex,
			HttpServletRequest request) {
		return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), request, Collections.emptyMap());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiErrorResponse> handleMethodArgumentNotValid(
			MethodArgumentNotValidException ex,
			HttpServletRequest request) {
		Map<String, String> fieldErrors = new LinkedHashMap<>();
		for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
			fieldErrors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
		}
		return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", request, fieldErrors);
	}

	@ExceptionHandler({
			MethodArgumentTypeMismatchException.class,
			MissingServletRequestParameterException.class,
			HttpMessageNotReadableException.class
	})
	public ResponseEntity<ApiErrorResponse> handleMalformedRequest(
			Exception ex,
			HttpServletRequest request) {
		String message = "Invalid request parameter or malformed JSON payload";
		if (ex instanceof MissingServletRequestParameterException missingEx) {
			message = "Missing required request parameter: " + missingEx.getParameterName();
		} else if (ex instanceof MethodArgumentTypeMismatchException mismatchEx) {
			message = "Invalid value for parameter '" + mismatchEx.getName() + "'";
		}
		return buildResponse(HttpStatus.BAD_REQUEST, message, request, Collections.emptyMap());
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiErrorResponse> handleAccessDenied(
			AccessDeniedException ex,
			HttpServletRequest request) {
		return buildResponse(HttpStatus.FORBIDDEN, "Access denied", request, Collections.emptyMap());
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiErrorResponse> handleUnexpectedException(
			Exception ex,
			HttpServletRequest request) {
		return buildResponse(
				HttpStatus.INTERNAL_SERVER_ERROR,
				"An unexpected internal error occurred",
				request,
				Collections.emptyMap()
		);
	}

	private ResponseEntity<ApiErrorResponse> buildResponse(
			HttpStatus status,
			String message,
			HttpServletRequest request,
			Map<String, String> fieldErrors) {
		ApiErrorResponse body = new ApiErrorResponse(
				LocalDateTime.now(),
				status.value(),
				status.getReasonPhrase(),
				message,
				request.getRequestURI(),
				fieldErrors
		);
		return ResponseEntity.status(status).body(body);
	}
}
