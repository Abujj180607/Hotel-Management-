package com.hotel.management.dto;

import com.hotel.management.enums.RoomStatus;
import com.hotel.management.enums.RoomType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class RoomResponse {

	private Long id;
	private String roomNumber;
	private RoomType roomType;
	private BigDecimal pricePerNight;
	private RoomStatus status;
	private Integer floor;
	private Integer capacity;
	private String description;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	public RoomResponse() {
	}

	public RoomResponse(
			Long id,
			String roomNumber,
			RoomType roomType,
			BigDecimal pricePerNight,
			RoomStatus status,
			Integer floor,
			Integer capacity,
			String description,
			LocalDateTime createdAt,
			LocalDateTime updatedAt) {
		this.id = id;
		this.roomNumber = roomNumber;
		this.roomType = roomType;
		this.pricePerNight = pricePerNight;
		this.status = status;
		this.floor = floor;
		this.capacity = capacity;
		this.description = description;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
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

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}
}
