package com.hotel.management.controller;

import com.hotel.management.dto.PaymentRequest;
import com.hotel.management.dto.PaymentResponse;
import com.hotel.management.dto.RefundRequest;
import com.hotel.management.security.OwnershipService;
import com.hotel.management.service.PaymentService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

	private final PaymentService paymentService;
	private final OwnershipService ownershipService;

	public PaymentController(PaymentService paymentService, OwnershipService ownershipService) {
		this.paymentService = paymentService;
		this.ownershipService = ownershipService;
	}

	@GetMapping("/booking/{bookingId}")
	public ResponseEntity<List<PaymentResponse>> getPaymentsByBooking(@PathVariable Long bookingId) {
		ownershipService.assertCanAccessBooking(bookingId);
		return ResponseEntity.ok(paymentService.getPaymentsByBooking(bookingId));
	}

	@GetMapping("/{id}")
	public ResponseEntity<PaymentResponse> getPaymentById(@PathVariable Long id) {
		ownershipService.assertCanAccessPayment(id);
		return ResponseEntity.ok(paymentService.getPaymentById(id));
	}

	@PostMapping
	public ResponseEntity<PaymentResponse> recordPayment(@Valid @RequestBody PaymentRequest request) {
		PaymentResponse created = paymentService.recordPayment(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(created);
	}

	@PostMapping("/{id}/refund")
	public ResponseEntity<PaymentResponse> refundPayment(
			@PathVariable Long id,
			@Valid @RequestBody RefundRequest request) {
		PaymentResponse refunded = paymentService.refundPayment(id, request);
		return ResponseEntity.status(HttpStatus.CREATED).body(refunded);
	}
}
