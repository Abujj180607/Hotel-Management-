package com.hotel.management.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class BookingRequest {

	@Size(max = 30, message = "Booking reference must not exceed 30 characters")
	private String bookingReference;

	@NotNull(message = "Customer ID is required")
	private Long customerId;

	@NotNull(message = "Room ID is required")
	private Long roomId;

	private Long handledByEmployeeId;

	@NotNull(message = "Check-in date is required")
	private LocalDate checkInDate;

	@NotNull(message = "Check-out date is required")
	private LocalDate checkOutDate;

	@NotNull(message = "Number of guests is required")
	@Min(value = 1, message = "Number of guests must be at least 1")
	private Integer numberOfGuests;

	@Size(max = 500, message = "Special requests must not exceed 500 characters")
	private String specialRequests;

	public BookingRequest() {
	}

	public BookingRequest(
			String bookingReference,
			Long customerId,
			Long roomId,
			Long handledByEmployeeId,
			LocalDate checkInDate,
			LocalDate checkOutDate,
			Integer numberOfGuests,
			String specialRequests) {
		this.bookingReference = bookingReference;
		this.customerId = customerId;
		this.roomId = roomId;
		this.handledByEmployeeId = handledByEmployeeId;
		this.checkInDate = checkInDate;
		this.checkOutDate = checkOutDate;
		this.numberOfGuests = numberOfGuests;
		this.specialRequests = specialRequests;
	}

	public String getBookingReference() {
		return bookingReference;
	}

	public void setBookingReference(String bookingReference) {
		this.bookingReference = bookingReference;
	}

	public Long getCustomerId() {
		return customerId;
	}

	public void setCustomerId(Long customerId) {
		this.customerId = customerId;
	}

	public Long getRoomId() {
		return roomId;
	}

	public void setRoomId(Long roomId) {
		this.roomId = roomId;
	}

	public Long getHandledByEmployeeId() {
		return handledByEmployeeId;
	}

	public void setHandledByEmployeeId(Long handledByEmployeeId) {
		this.handledByEmployeeId = handledByEmployeeId;
	}

	public LocalDate getCheckInDate() {
		return checkInDate;
	}

	public void setCheckInDate(LocalDate checkInDate) {
		this.checkInDate = checkInDate;
	}

	public LocalDate getCheckOutDate() {
		return checkOutDate;
	}

	public void setCheckOutDate(LocalDate checkOutDate) {
		this.checkOutDate = checkOutDate;
	}

	public Integer getNumberOfGuests() {
		return numberOfGuests;
	}

	public void setNumberOfGuests(Integer numberOfGuests) {
		this.numberOfGuests = numberOfGuests;
	}

	public String getSpecialRequests() {
		return specialRequests;
	}

	public void setSpecialRequests(String specialRequests) {
		this.specialRequests = specialRequests;
	}
}
