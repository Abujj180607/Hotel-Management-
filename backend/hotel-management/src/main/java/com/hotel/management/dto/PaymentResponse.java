package com.hotel.management.dto;

import com.hotel.management.enums.PaymentMethod;
import com.hotel.management.enums.PaymentStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PaymentResponse {

	private Long id;
	private String transactionReference;
	private Long bookingId;
	private String bookingReference;
	private BigDecimal amount;
	private LocalDateTime paymentDate;
	private PaymentMethod paymentMethod;
	private PaymentStatus status;
	private Long originalPaymentId;
	private String originalTransactionReference;
	private String notes;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	public PaymentResponse() {
	}

	public PaymentResponse(
			Long id,
			String transactionReference,
			Long bookingId,
			String bookingReference,
			BigDecimal amount,
			LocalDateTime paymentDate,
			PaymentMethod paymentMethod,
			PaymentStatus status,
			Long originalPaymentId,
			String originalTransactionReference,
			String notes,
			LocalDateTime createdAt,
			LocalDateTime updatedAt) {
		this.id = id;
		this.transactionReference = transactionReference;
		this.bookingId = bookingId;
		this.bookingReference = bookingReference;
		this.amount = amount;
		this.paymentDate = paymentDate;
		this.paymentMethod = paymentMethod;
		this.status = status;
		this.originalPaymentId = originalPaymentId;
		this.originalTransactionReference = originalTransactionReference;
		this.notes = notes;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getTransactionReference() {
		return transactionReference;
	}

	public void setTransactionReference(String transactionReference) {
		this.transactionReference = transactionReference;
	}

	public Long getBookingId() {
		return bookingId;
	}

	public void setBookingId(Long bookingId) {
		this.bookingId = bookingId;
	}

	public String getBookingReference() {
		return bookingReference;
	}

	public void setBookingReference(String bookingReference) {
		this.bookingReference = bookingReference;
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

	public Long getOriginalPaymentId() {
		return originalPaymentId;
	}

	public void setOriginalPaymentId(Long originalPaymentId) {
		this.originalPaymentId = originalPaymentId;
	}

	public String getOriginalTransactionReference() {
		return originalTransactionReference;
	}

	public void setOriginalTransactionReference(String originalTransactionReference) {
		this.originalTransactionReference = originalTransactionReference;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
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
