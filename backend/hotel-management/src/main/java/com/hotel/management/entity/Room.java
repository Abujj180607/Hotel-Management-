package com.hotel.management.entity;

import com.hotel.management.enums.RoomStatus;
import com.hotel.management.enums.RoomType;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(
		name = "rooms",
		uniqueConstraints = @UniqueConstraint(name = "uk_rooms_room_number", columnNames = "room_number")
)
@AttributeOverride(name = "id", column = @Column(name = "room_id"))
public class Room extends BaseEntity {

	@NotBlank(message = "Room number is required")
	@Size(max = 20, message = "Room number must not exceed 20 characters")
	@Column(name = "room_number", nullable = false, length = 20)
	private String roomNumber;

	@NotNull(message = "Room type is required")
	@Enumerated(EnumType.STRING)
	@Column(name = "room_type", nullable = false, length = 20)
	private RoomType roomType;

	@NotNull(message = "Price per night is required")
	@DecimalMin(value = "0.01", message = "Price per night must be greater than zero")
	@Digits(integer = 10, fraction = 2, message = "Price per night must have at most 2 decimal places")
	@Column(name = "price_per_night", nullable = false, precision = 12, scale = 2)
	private BigDecimal pricePerNight;

	@NotNull(message = "Room status is required")
	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 20)
	private RoomStatus status;

	@NotNull(message = "Floor is required")
	@Min(value = 0, message = "Floor cannot be negative")
	@Column(name = "floor", nullable = false)
	private Integer floor;

	@NotNull(message = "Capacity is required")
	@Min(value = 1, message = "Capacity must be at least 1")
	@Column(name = "capacity", nullable = false)
	private Integer capacity;

	@Size(max = 500, message = "Description must not exceed 500 characters")
	@Column(name = "description", length = 500)
	private String description;

	protected Room() {
	}

	public Room(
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

	public BigDecimal calculatePriceForNights(long nights) {
		if (nights < 1) {
			throw new IllegalArgumentException("Number of nights must be at least 1");
		}
		if (this.pricePerNight == null) {
			throw new IllegalStateException("Room price per night must not be null");
		}
		return this.pricePerNight.multiply(BigDecimal.valueOf(nights)).setScale(2, RoundingMode.HALF_UP);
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
