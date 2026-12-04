package com.hotel.management.dto;

import java.time.LocalDate;

public class RoomAvailabilityResponse {

	private Long roomId;
	private LocalDate checkInDate;
	private LocalDate checkOutDate;
	private boolean available;

	public RoomAvailabilityResponse() {
	}

	public RoomAvailabilityResponse(Long roomId, LocalDate checkInDate, LocalDate checkOutDate, boolean available) {
		this.roomId = roomId;
		this.checkInDate = checkInDate;
		this.checkOutDate = checkOutDate;
		this.available = available;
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

	public boolean isAvailable() {
		return available;
	}

	public void setAvailable(boolean available) {
		this.available = available;
	}
}
