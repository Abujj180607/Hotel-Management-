package com.hotel.management.service;

import com.hotel.management.dto.PaymentRequest;
import com.hotel.management.dto.PaymentResponse;
import com.hotel.management.dto.RefundRequest;
import com.hotel.management.enums.PaymentStatus;
import java.util.List;

public interface PaymentService {

	PaymentResponse recordPayment(PaymentRequest request);

	PaymentResponse refundPayment(Long originalPaymentId, RefundRequest request);

	PaymentResponse getPaymentById(Long id);

	PaymentResponse getPaymentByTransactionReference(String transactionReference);

	List<PaymentResponse> getPaymentsByBooking(Long bookingId);

	List<PaymentResponse> getAllPayments();

	PaymentResponse updatePaymentStatus(Long id, PaymentStatus status, String notes);
}
