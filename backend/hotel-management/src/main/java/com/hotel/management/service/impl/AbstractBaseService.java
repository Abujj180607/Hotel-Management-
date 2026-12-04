package com.hotel.management.service.impl;

import com.hotel.management.enums.BookingStatus;
import com.hotel.management.exception.InvalidBookingException;
import com.hotel.management.exception.ValidationException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

public abstract class AbstractBaseService {

	protected static final Set<BookingStatus> BLOCKING_BOOKING_STATUSES = EnumSet.of(
			BookingStatus.PENDING,
			BookingStatus.CONFIRMED,
			BookingStatus.CHECKED_IN
	);

	private static final Validator VALIDATOR;

	static {
		ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
		VALIDATOR = factory.getValidator();
	}

	protected AbstractBaseService() {
	}

	protected <T> void validateRequest(T request) {
		if (request == null) {
			throw new ValidationException("Request must not be null");
		}
		Set<ConstraintViolation<T>> violations = VALIDATOR.validate(request);
		if (!violations.isEmpty()) {
			String message = violations.stream()
					.map(ConstraintViolation::getMessage)
					.sorted()
					.collect(Collectors.joining("; "));
			throw new ValidationException(message);
		}
	}

	protected Long requirePositiveId(Long id, String fieldName) {
		if (id == null || id <= 0) {
			throw new ValidationException(fieldName + " must be a positive ID");
		}
		return id;
	}

	protected String requireNonBlank(String value, String fieldName) {
		if (value == null || value.isBlank()) {
			throw new ValidationException(fieldName + " must not be blank");
		}
		return value.trim();
	}

	protected String normalizeOptional(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}

	protected void validateDateRange(LocalDate checkInDate, LocalDate checkOutDate) {
		if (checkInDate == null || checkOutDate == null) {
			throw new InvalidBookingException("Check-in date and check-out date are required");
		}
		if (!checkOutDate.isAfter(checkInDate)) {
			throw new InvalidBookingException("Check-out date must be after check-in date");
		}
	}
}
