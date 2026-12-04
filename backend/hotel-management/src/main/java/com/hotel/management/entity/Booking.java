package com.hotel.management.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.hotel.management.enums.BookingStatus;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(
		name = "bookings",
		uniqueConstraints = @UniqueConstraint(name = "uk_bookings_reference", columnNames = "booking_reference")
)
@AttributeOverride(name = "id", column = @Column(name = "booking_id"))
public class Booking extends BaseEntity implements Billable {

	@NotBlank(message = "Booking reference is required")
	@Size(max = 30, message = "Booking reference must not exceed 30 characters")
	@Column(name = "booking_reference", nullable = false, length = 30)
	private String bookingReference;

	@NotNull(message = "Customer is required")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "customer_id", nullable = false)
	private Customer customer;

	@NotNull(message = "Room is required")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "room_id", nullable = false)
	private Room room;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "handled_by_employee_id")
	private Employee handledBy;

	@NotNull(message = "Check-in date is required")
	@Column(name = "check_in_date", nullable = false)
	private LocalDate checkInDate;

	@NotNull(message = "Check-out date is required")
	@Column(name = "check_out_date", nullable = false)
	private LocalDate checkOutDate;

	@NotNull(message = "Number of guests is required")
	@Min(value = 1, message = "Number of guests must be at least 1")
	@Column(name = "number_of_guests", nullable = false)
	private Integer numberOfGuests;

	@NotNull(message = "Total amount is required")
	@DecimalMin(value = "0.01", message = "Total amount must be greater than zero")
	@Digits(integer = 10, fraction = 2, message = "Total amount must have at most 2 decimal places")
	@Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
	private BigDecimal totalAmount;

	@NotNull(message = "Booking status is required")
	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 20)
	private BookingStatus status;

	@Size(max = 500, message = "Special requests must not exceed 500 characters")
	@Column(name = "special_requests", length = 500)
	private String specialRequests;

	@JsonManagedReference
	@OneToMany(mappedBy = "booking", cascade = {CascadeType.PERSIST, CascadeType.MERGE}, fetch = FetchType.LAZY)
	private List<Payment> payments = new ArrayList<>();

	protected Booking() {
	}

	public Booking(
			String bookingReference,
			Customer customer,
			Room room,
			LocalDate checkInDate,
			LocalDate checkOutDate,
			Integer numberOfGuests,
			BookingStatus status) {
		this.bookingReference = bookingReference;
		this.customer = customer;
		this.room = room;
		this.checkInDate = checkInDate;
		this.checkOutDate = checkOutDate;
		this.numberOfGuests = numberOfGuests;
		this.status = status;
		this.totalAmount = calculateTotalAmount();
	}

	@PrePersist
	@PreUpdate
	protected void ensureTotalAmountBeforeSave() {
		if (this.totalAmount == null) {
			this.totalAmount = calculateTotalAmount();
		}
	}

	@JsonIgnore
	@AssertTrue(message = "Check-out date must be after check-in date")
	public boolean isCheckOutAfterCheckIn() {
		if (checkInDate == null || checkOutDate == null) {
			return true;
		}
		return checkOutDate.isAfter(checkInDate);
	}

	@JsonIgnore
	@AssertTrue(message = "Number of guests must not exceed room capacity")
	public boolean isGuestCountWithinRoomCapacity() {
		if (room == null || numberOfGuests == null || room.getCapacity() == null) {
			return true;
		}
		return numberOfGuests <= room.getCapacity();
	}

	@Override
	public BigDecimal calculateTotalAmount() {
		if (room == null) {
			throw new IllegalStateException("Room is required to calculate booking total");
		}
		if (checkInDate == null || checkOutDate == null) {
			throw new IllegalStateException("Check-in and check-out dates are required to calculate booking total");
		}
		if (!checkOutDate.isAfter(checkInDate)) {
			throw new IllegalArgumentException("Check-out date must be after check-in date");
		}
		long nights = ChronoUnit.DAYS.between(checkInDate, checkOutDate);
		return room.calculatePriceForNights(nights).setScale(2, RoundingMode.HALF_UP);
	}

	public void reschedule(LocalDate newCheckInDate, LocalDate newCheckOutDate) {
		if (newCheckInDate == null || newCheckOutDate == null) {
			throw new IllegalArgumentException("Check-in and check-out dates must not be null");
		}
		if (!newCheckOutDate.isAfter(newCheckInDate)) {
			throw new IllegalArgumentException("Check-out date must be after check-in date");
		}
		this.checkInDate = newCheckInDate;
		this.checkOutDate = newCheckOutDate;
		recalculateTotalIfReady();
	}

	public void addPayment(Payment payment) {
		if (payment == null) {
			throw new IllegalArgumentException("Payment must not be null");
		}
		boolean duplicate = this.payments.stream().anyMatch(existing ->
				existing == payment
						|| existing.equals(payment)
						|| (existing.getTransactionReference() != null
								&& existing.getTransactionReference().equals(payment.getTransactionReference())));
		if (!duplicate) {
			this.payments.add(payment);
		}
		if (payment.getBooking() != this) {
			payment.setBooking(this);
		}
	}

	private void recalculateTotalIfReady() {
		if (room != null && checkInDate != null && checkOutDate != null && checkOutDate.isAfter(checkInDate)) {
			this.totalAmount = calculateTotalAmount();
		} else {
			this.totalAmount = null;
		}
	}

	public String getBookingReference() {
		return bookingReference;
	}

	public void setBookingReference(String bookingReference) {
		this.bookingReference = bookingReference;
	}

	public Customer getCustomer() {
		return customer;
	}

	public void setCustomer(Customer customer) {
		this.customer = customer;
	}

	public Room getRoom() {
		return room;
	}

	public void setRoom(Room room) {
		this.room = room;
		recalculateTotalIfReady();
	}

	public Employee getHandledBy() {
		return handledBy;
	}

	public void setHandledBy(Employee handledBy) {
		this.handledBy = handledBy;
	}

	public LocalDate getCheckInDate() {
		return checkInDate;
	}

	public void setCheckInDate(LocalDate checkInDate) {
		this.checkInDate = checkInDate;
		recalculateTotalIfReady();
	}

	public LocalDate getCheckOutDate() {
		return checkOutDate;
	}

	public void setCheckOutDate(LocalDate checkOutDate) {
		this.checkOutDate = checkOutDate;
		recalculateTotalIfReady();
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
		this.totalAmount = totalAmount != null ? totalAmount.setScale(2, RoundingMode.HALF_UP) : null;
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

	public List<Payment> getPayments() {
		return Collections.unmodifiableList(payments);
	}
}
