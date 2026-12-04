package com.hotel.management.dto;

import com.hotel.management.enums.RoomStatus;
import com.hotel.management.enums.RoomType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public class RoomRequest {

	@NotBlank(message = "Room number is required")
	@Size(max = 20, message = "Room number must not exceed 20 characters")
	private String roomNumber;

	@NotNull(message = "Room type is required")
	private RoomType roomType;

	@NotNull(message = "Price per night is required")
	@DecimalMin(value = "0.01", message = "Price per night must be greater than zero")
	@Digits(integer = 10, fraction = 2, message = "Price per night must have at most 2 decimal places")
	private BigDecimal pricePerNight;

	@NotNull(message = "Room status is required")
	private RoomStatus status;

	@NotNull(message = "Floor is required")
	@Min(value = 0, message = "Floor cannot be negative")
	private Integer floor;

	@NotNull(message = "Capacity is required")
	@Min(value = 1, message = "Capacity must be at least 1")
	private Integer capacity;

	@Size(max = 500, message = "Description must not exceed 500 characters")
	private String description;

	public RoomRequest() {
	}

	public RoomRequest(
			String roomNumber,
			RoomType roomType,
			BigDecimal pricePerNight,
			RoomStatus status,
			Integer floor,
			Integer capacity,
			String description) {
		this.roomNumber = roomNumber;
		this.roomType = roomType;
		this.pricePerNight = pricePerNight;
		this.status = status;
		this.floor = floor;
		this.capacity = capacity;
		this.description = description;
	}

	public String getRoomNumber() {
		return roomNumber;
	}

	public void setRoomNumber(String roomNumber) {
		this.roomNumber = roomNumber;
	}

	public RoomType getRoomType() {
		return roomType;
	}

	public void setRoomType(RoomType roomType) {
		this.roomType = roomType;
	}

	public BigDecimal getPricePerNight() {
		return pricePerNight;
	}

	public void setPricePerNight(BigDecimal pricePerNight) {
		this.pricePerNight = pricePerNight;
	}

	public RoomStatus getStatus() {
		return status;
	}

	public void setStatus(RoomStatus status) {
		this.status = status;
	}

	public Integer getFloor() {
		return floor;
	}

	public void setFloor(Integer floor) {
		this.floor = floor;
	}

	public Integer getCapacity() {
		return capacity;
	}

	public void setCapacity(Integer capacity) {
		this.capacity = capacity;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}
}
