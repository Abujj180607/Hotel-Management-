package com.hotel.management.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.hotel.management.enums.PaymentMethod;
import com.hotel.management.enums.PaymentStatus;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
		name = "payments",
		uniqueConstraints = @UniqueConstraint(name = "uk_payments_transaction_ref", columnNames = "transaction_reference")
)
@AttributeOverride(name = "id", column = @Column(name = "payment_id"))
public class Payment extends BaseEntity {

	@NotBlank(message = "Transaction reference is required")
	@Size(max = 64, message = "Transaction reference must not exceed 64 characters")
	@Column(name = "transaction_reference", nullable = false, length = 64)
	private String transactionReference;

	@JsonBackReference
	@NotNull(message = "Booking is required")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "booking_id", nullable = false)
	private Booking booking;

	@NotNull(message = "Payment amount is required")
	@DecimalMin(value = "0.01", message = "Payment amount must be greater than zero")
	@Digits(integer = 10, fraction = 2, message = "Payment amount must have at most 2 decimal places")
	@Column(name = "amount", nullable = false, precision = 12, scale = 2)
	private BigDecimal amount;

	@NotNull(message = "Payment date is required")
	@Column(name = "payment_date", nullable = false)
	private LocalDateTime paymentDate;

	@NotNull(message = "Payment method is required")
	@Enumerated(EnumType.STRING)
	@Column(name = "payment_method", nullable = false, length = 30)
	private PaymentMethod paymentMethod;

	@NotNull(message = "Payment status is required")
	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 20)
	private PaymentStatus status;

	@Size(max = 255, message = "Notes must not exceed 255 characters")
	@Column(name = "notes", length = 255)
	private String notes;

	@JsonIgnore
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "original_payment_id")
	private Payment originalPayment;

	protected Payment() {
	}

	public Payment(
			String transactionReference,
			Booking booking,
			BigDecimal amount,
			LocalDateTime paymentDate,
			PaymentMethod paymentMethod,
			PaymentStatus status,
			String notes) {
		if (booking == null) {
			throw new IllegalArgumentException("Payment must belong to a booking");
		}
		this.transactionReference = transactionReference;
		this.amount = amount;
		this.paymentDate = paymentDate;
		this.paymentMethod = paymentMethod;
		this.status = status;
		this.notes = notes;
		booking.addPayment(this);
	}

	public String getTransactionReference() {
		return transactionReference;
	}

	public void setTransactionReference(String transactionReference) {
		this.transactionReference = transactionReference;
	}

	public Booking getBooking() {
		return booking;
	}

	public void setBooking(Booking booking) {
		if (booking == null) {
			throw new IllegalArgumentException("Payment must belong to a booking");
		}
		this.booking = booking;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public LocalDateTime getPaymentDate() {
		return paymentDate;
	}

	public void setPaymentDate(LocalDateTime paymentDate) {
		this.paymentDate = paymentDate;
	}

	public PaymentMethod getPaymentMethod() {
		return paymentMethod;
	}

	public void setPaymentMethod(PaymentMethod paymentMethod) {
		this.paymentMethod = paymentMethod;
	}

	public PaymentStatus getStatus() {
		return status;
	}

	public void setStatus(PaymentStatus status) {
		this.status = status;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public Payment getOriginalPayment() {
		return originalPayment;
	}

	public void setOriginalPayment(Payment originalPayment) {
		this.originalPayment = originalPayment;
	}
}
