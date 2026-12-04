package com.hotel.management.dto;

import com.hotel.management.enums.PaymentMethod;
import com.hotel.management.enums.PaymentStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public class PaymentRequest {

	@NotNull(message = "Booking ID is required")
	private Long bookingId;

	@NotBlank(message = "Transaction reference is required")
	@Size(max = 64, message = "Transaction reference must not exceed 64 characters")
	private String transactionReference;

	@NotNull(message = "Payment amount is required")
	@DecimalMin(value = "0.01", message = "Payment amount must be greater than zero")
	@Digits(integer = 10, fraction = 2, message = "Payment amount must have at most 2 decimal places")
	private BigDecimal amount;

	@NotNull(message = "Payment method is required")
	private PaymentMethod paymentMethod;

	private PaymentStatus status = PaymentStatus.COMPLETED;

	@Size(max = 255, message = "Notes must not exceed 255 characters")
	private String notes;

	public PaymentRequest() {
	}

	public PaymentRequest(
			Long bookingId,
			String transactionReference,
			BigDecimal amount,
			PaymentMethod paymentMethod,
			PaymentStatus status,
			String notes) {
		this.bookingId = bookingId;
		this.transactionReference = transactionReference;
		this.amount = amount;
		this.paymentMethod = paymentMethod;
		this.status = status;
		this.notes = notes;
	}

	public Long getBookingId() {
		return bookingId;
	}

	public void setBookingId(Long bookingId) {
		this.bookingId = bookingId;
	}

	public String getTransactionReference() {
		return transactionReference;
	}

	public void setTransactionReference(String transactionReference) {
		this.transactionReference = transactionReference;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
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
}
