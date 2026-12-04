package com.hotel.management.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class BookingRescheduleRequest {

	private Long roomId;

	@NotNull(message = "Check-in date is required")
	private LocalDate checkInDate;

	@NotNull(message = "Check-out date is required")
	private LocalDate checkOutDate;

	@Min(value = 1, message = "Number of guests must be at least 1")
	private Integer numberOfGuests;

	@Size(max = 500, message = "Special requests must not exceed 500 characters")
	private String specialRequests;

	public BookingRescheduleRequest() {
	}

	public BookingRescheduleRequest(
			Long roomId,
			LocalDate checkInDate,
			LocalDate checkOutDate,
			Integer numberOfGuests,
			String specialRequests) {
		this.roomId = roomId;
		this.checkInDate = checkInDate;
		this.checkOutDate = checkOutDate;
		this.numberOfGuests = numberOfGuests;
		this.specialRequests = specialRequests;
	}

	public Long getRoomId() {
		return roomId;
	}

	public void setRoomId(Long roomId) {
		this.roomId = roomId;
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
