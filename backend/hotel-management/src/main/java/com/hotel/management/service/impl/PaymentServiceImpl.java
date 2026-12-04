package com.hotel.management.service.impl;

import com.hotel.management.dto.PaymentRequest;
import com.hotel.management.dto.PaymentResponse;
import com.hotel.management.dto.RefundRequest;
import com.hotel.management.entity.Booking;
import com.hotel.management.entity.Payment;
import com.hotel.management.enums.BookingStatus;
import com.hotel.management.enums.PaymentMethod;
import com.hotel.management.enums.PaymentStatus;
import com.hotel.management.exception.DuplicateResourceException;
import com.hotel.management.exception.InvalidPaymentException;
import com.hotel.management.exception.ResourceNotFoundException;
import com.hotel.management.repository.BookingRepository;
import com.hotel.management.repository.PaymentRepository;
import com.hotel.management.service.PaymentService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PaymentServiceImpl extends AbstractBaseService implements PaymentService {

	private final PaymentRepository paymentRepository;
	private final BookingRepository bookingRepository;

	public PaymentServiceImpl(PaymentRepository paymentRepository, BookingRepository bookingRepository) {
		this.paymentRepository = paymentRepository;
		this.bookingRepository = bookingRepository;
	}

	@Override
	@Transactional
	public PaymentResponse recordPayment(PaymentRequest request) {
		validateRequest(request);
		String transactionReference = requireNonBlank(request.getTransactionReference(), "Transaction reference");
		if (paymentRepository.existsByTransactionReference(transactionReference)) {
			throw new DuplicateResourceException("Transaction reference already exists: " + transactionReference);
		}

		Booking booking = bookingRepository.findById(request.getBookingId())
				.orElseThrow(() -> new ResourceNotFoundException("Booking not found with ID: " + request.getBookingId()));

		if (booking.getStatus() == BookingStatus.CANCELLED) {
			throw new InvalidPaymentException("Cannot record payment for a cancelled booking");
		}

		PaymentStatus targetStatus = request.getStatus() != null ? request.getStatus() : PaymentStatus.COMPLETED;
		if (targetStatus == PaymentStatus.REFUNDED) {
			throw new InvalidPaymentException("Use refundPayment to issue a refund against a completed payment");
		}

		BigDecimal normalizedAmount = request.getAmount().setScale(2, RoundingMode.HALF_UP);
		if (targetStatus == PaymentStatus.COMPLETED || targetStatus == PaymentStatus.PENDING) {
			validatePaymentAgainstBookingBalance(booking, normalizedAmount, null);
		}

		Payment payment = new Payment(
				transactionReference,
				booking,
				normalizedAmount,
				LocalDateTime.now(),
				request.getPaymentMethod(),
				targetStatus,
				normalizeOptional(request.getNotes())
		);
		return toResponse(paymentRepository.save(payment));
	}

	@Override
	@Transactional
	public PaymentResponse refundPayment(Long originalPaymentId, RefundRequest request) {
		requirePositiveId(originalPaymentId, "Original payment ID");
		validateRequest(request);

		String refundTxRef = requireNonBlank(request.getTransactionReference(), "Refund transaction reference");
		if (paymentRepository.existsByTransactionReference(refundTxRef)) {
			throw new DuplicateResourceException("Transaction reference already exists: " + refundTxRef);
		}

		Payment originalPayment = findPaymentOrThrow(originalPaymentId);
		if (originalPayment.getStatus() != PaymentStatus.COMPLETED) {
			throw new InvalidPaymentException(
					"Only completed payments can be refunded; current status: " + originalPayment.getStatus());
		}

		BigDecimal refundAmount = request.getAmount().setScale(2, RoundingMode.HALF_UP);
		BigDecimal alreadyRefunded = paymentRepository.findByOriginalPaymentId(originalPaymentId).stream()
				.filter(p -> p.getStatus() == PaymentStatus.REFUNDED)
				.map(Payment::getAmount)
				.reduce(BigDecimal.ZERO, BigDecimal::add);

		BigDecimal remainingRefundable = originalPayment.getAmount().subtract(alreadyRefunded);
		if (refundAmount.compareTo(remainingRefundable) > 0) {
			throw new InvalidPaymentException(
					"Refund amount (" + refundAmount + ") exceeds remaining refundable amount (" + remainingRefundable + ")");
		}

		PaymentMethod refundMethod = request.getPaymentMethod() != null
				? request.getPaymentMethod()
				: originalPayment.getPaymentMethod();

		Payment refundPayment = new Payment(
				refundTxRef,
				originalPayment.getBooking(),
				refundAmount,
				LocalDateTime.now(),
				refundMethod,
				PaymentStatus.REFUNDED,
				normalizeOptional(request.getNotes())
		);
		refundPayment.setOriginalPayment(originalPayment);
		return toResponse(paymentRepository.save(refundPayment));
	}

	@Override
	public PaymentResponse getPaymentById(Long id) {
		requirePositiveId(id, "Payment ID");
		return toResponse(findPaymentOrThrow(id));
	}

	@Override
	public PaymentResponse getPaymentByTransactionReference(String transactionReference) {
		String normalized = requireNonBlank(transactionReference, "Transaction reference");
		Payment payment = paymentRepository.findByTransactionReference(normalized)
				.orElseThrow(() -> new ResourceNotFoundException(
						"Payment not found with transaction reference: " + normalized));
		return toResponse(payment);
	}

	@Override
	public List<PaymentResponse> getPaymentsByBooking(Long bookingId) {
		requirePositiveId(bookingId, "Booking ID");
		if (!bookingRepository.existsById(bookingId)) {
			throw new ResourceNotFoundException("Booking not found with ID: " + bookingId);
		}
		return paymentRepository.findByBookingId(bookingId).stream()
				.map(this::toResponse)
				.toList();
	}

	@Override
	public List<PaymentResponse> getAllPayments() {
		return paymentRepository.findAll().stream()
				.map(this::toResponse)
				.toList();
	}

	@Override
	@Transactional
	public PaymentResponse updatePaymentStatus(Long id, PaymentStatus status, String notes) {
		requirePositiveId(id, "Payment ID");
		if (status == null) {
			throw new InvalidPaymentException("Payment status is required");
		}
		if (status == PaymentStatus.REFUNDED) {
			throw new InvalidPaymentException("Use refundPayment to issue a refund against a completed payment");
		}
		Payment payment = findPaymentOrThrow(id);
		if (payment.getStatus() == PaymentStatus.REFUNDED || payment.getStatus() == PaymentStatus.COMPLETED) {
			throw new InvalidPaymentException(
					"Cannot change status of an already " + payment.getStatus() + " payment");
		}
		if (status == PaymentStatus.COMPLETED) {
			validatePaymentAgainstBookingBalance(payment.getBooking(), payment.getAmount(), payment.getId());
		}
		payment.setStatus(status);
		if (notes != null) {
			payment.setNotes(normalizeOptional(notes));
		}
		return toResponse(paymentRepository.save(payment));
	}

	private void validatePaymentAgainstBookingBalance(Booking booking, BigDecimal amount, Long excludePaymentId) {
		List<Payment> existingPayments = paymentRepository.findByBookingId(booking.getId());
		BigDecimal completedTotal = existingPayments.stream()
				.filter(p -> excludePaymentId == null || !excludePaymentId.equals(p.getId()))
				.filter(p -> p.getStatus() == PaymentStatus.COMPLETED)
				.map(Payment::getAmount)
				.reduce(BigDecimal.ZERO, BigDecimal::add);

		BigDecimal refundedTotal = existingPayments.stream()
				.filter(p -> p.getStatus() == PaymentStatus.REFUNDED)
				.map(Payment::getAmount)
				.reduce(BigDecimal.ZERO, BigDecimal::add);

		BigDecimal netPaid = completedTotal.subtract(refundedTotal);
		BigDecimal remainingBalance = booking.getTotalAmount().subtract(netPaid);
		if (amount.compareTo(remainingBalance) > 0) {
			throw new InvalidPaymentException(
					"Payment amount (" + amount + ") exceeds remaining booking balance (" + remainingBalance + ")");
		}
	}

	private Payment findPaymentOrThrow(Long id) {
		return paymentRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Payment not found with ID: " + id));
	}

	private PaymentResponse toResponse(Payment payment) {
		Booking booking = payment.getBooking();
		Payment original = payment.getOriginalPayment();
		return new PaymentResponse(
				payment.getId(),
				payment.getTransactionReference(),
				booking.getId(),
				booking.getBookingReference(),
				payment.getAmount(),
				payment.getPaymentDate(),
				payment.getPaymentMethod(),
				payment.getStatus(),
				original != null ? original.getId() : null,
				original != null ? original.getTransactionReference() : null,
				payment.getNotes(),
				payment.getCreatedAt(),
				payment.getUpdatedAt()
		);
	}
}
