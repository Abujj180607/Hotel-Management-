package com.hotel.management.dto;

import com.hotel.management.enums.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public class RefundRequest {

	@NotBlank(message = "Refund transaction reference is required")
	@Size(max = 64, message = "Transaction reference must not exceed 64 characters")
	private String transactionReference;

	@NotNull(message = "Refund amount is required")
	@DecimalMin(value = "0.01", message = "Refund amount must be greater than zero")
	@Digits(integer = 10, fraction = 2, message = "Refund amount must have at most 2 decimal places")
	private BigDecimal amount;

	private PaymentMethod paymentMethod;

	@Size(max = 255, message = "Notes must not exceed 255 characters")
	private String notes;

	public RefundRequest() {
	}

	public RefundRequest(
			String transactionReference,
			BigDecimal amount,
			PaymentMethod paymentMethod,
			String notes) {
		this.transactionReference = transactionReference;
		this.amount = amount;
		this.paymentMethod = paymentMethod;
		this.notes = notes;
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

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}
}
