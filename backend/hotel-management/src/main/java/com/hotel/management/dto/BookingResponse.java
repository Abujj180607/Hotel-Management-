package com.hotel.management.dto;

import com.hotel.management.enums.BookingStatus;
import com.hotel.management.enums.RoomType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class BookingResponse {

	private Long id;
	private String bookingReference;
	private Long customerId;
	private String customerName;
	private Long roomId;
	private String roomNumber;
	private RoomType roomType;
	private Long handledByEmployeeId;
	private LocalDate checkInDate;
	private LocalDate checkOutDate;
	private Integer numberOfGuests;
	private BigDecimal totalAmount;
	private BookingStatus status;
	private String specialRequests;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	public BookingResponse() {
	}

	public BookingResponse(
			Long id,
			String bookingReference,
			Long customerId,
			String customerName,
			Long roomId,
			String roomNumber,
			RoomType roomType,
			Long handledByEmployeeId,
			LocalDate checkInDate,
			LocalDate checkOutDate,
			Integer numberOfGuests,
			BigDecimal totalAmount,
			BookingStatus status,
			String specialRequests,
			LocalDateTime createdAt,
			LocalDateTime updatedAt) {
		this.id = id;
		this.bookingReference = bookingReference;
		this.customerId = customerId;
		this.customerName = customerName;
		this.roomId = roomId;
		this.roomNumber = roomNumber;
		this.roomType = roomType;
		this.handledByEmployeeId = handledByEmployeeId;
		this.checkInDate = checkInDate;
		this.checkOutDate = checkOutDate;
		this.numberOfGuests = numberOfGuests;
		this.totalAmount = totalAmount;
		this.status = status;
		this.specialRequests = specialRequests;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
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

	public String getCustomerName() {
		return customerName;
	}

	public void setCustomerName(String customerName) {
		this.customerName = customerName;
	}

	public Long getRoomId() {
		return roomId;
	}

	public void setRoomId(Long roomId) {
		this.roomId = roomId;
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

	public BigDecimal getTotalAmount() {
		return totalAmount;
	}

	public void setTotalAmount(BigDecimal totalAmount) {
		this.totalAmount = totalAmount;
	}

	public BookingStatus getStatus() {
		return status;
	}

	public void setStatus(BookingStatus status) {
		this.status = status;
	}

	public String getSpecialRequests() {
		return specialRequests;
	}

	public void setSpecialRequests(String specialRequests) {
		this.specialRequests = specialRequests;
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
