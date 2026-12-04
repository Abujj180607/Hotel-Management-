package com.hotel.management.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.hotel.management.dto.PaymentRequest;
import com.hotel.management.dto.PaymentResponse;
import com.hotel.management.dto.RefundRequest;
import com.hotel.management.entity.Booking;
import com.hotel.management.entity.Customer;
import com.hotel.management.entity.Payment;
import com.hotel.management.entity.Room;
import com.hotel.management.enums.BookingStatus;
import com.hotel.management.enums.PaymentMethod;
import com.hotel.management.enums.PaymentStatus;
import com.hotel.management.enums.RoomStatus;
import com.hotel.management.enums.RoomType;
import com.hotel.management.exception.DuplicateResourceException;
import com.hotel.management.exception.InvalidPaymentException;
import com.hotel.management.repository.BookingRepository;
import com.hotel.management.repository.PaymentRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

	@Mock
	private PaymentRepository paymentRepository;

	@Mock
	private BookingRepository bookingRepository;

	@InjectMocks
	private PaymentServiceImpl paymentService;

	@Test
	void recordPayment_savesPaymentAgainstBooking() {
		Booking booking = buildBooking(1L, new BigDecimal("200.00"), 2, BookingStatus.CONFIRMED);
		when(paymentRepository.existsByTransactionReference("TXN-100")).thenReturn(false);
		when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
		when(paymentRepository.findByBookingId(1L)).thenReturn(Collections.emptyList());
		when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
			Payment saved = invocation.getArgument(0);
			ReflectionTestUtils.setField(saved, "id", 50L);
			return saved;
		});

		PaymentRequest request = new PaymentRequest(
				1L, "TXN-100", new BigDecimal("200.00"), PaymentMethod.CREDIT_CARD, PaymentStatus.COMPLETED, "Full payment");

		PaymentResponse response = paymentService.recordPayment(request);

		assertEquals(50L, response.getId());
		assertEquals("TXN-100", response.getTransactionReference());
		assertEquals(PaymentStatus.COMPLETED, response.getStatus());
		assertEquals(new BigDecimal("200.00"), response.getAmount());
	}

	@Test
	void recordPayment_duplicateTransactionReference_throwsDuplicateResourceException() {
		when(paymentRepository.existsByTransactionReference("TXN-DUP")).thenReturn(true);

		PaymentRequest request = new PaymentRequest(
				1L, "TXN-DUP", new BigDecimal("100.00"), PaymentMethod.UPI, PaymentStatus.COMPLETED, null);

		assertThrows(DuplicateResourceException.class, () -> paymentService.recordPayment(request));
	}

	@Test
	void refundPayment_createsTraceableRefundEntry() {
		Booking booking = buildBooking(1L, new BigDecimal("200.00"), 2, BookingStatus.CONFIRMED);
		Payment original = new Payment(
				"TXN-ORIG-1",
				booking,
				new BigDecimal("200.00"),
				LocalDateTime.now().minusDays(1),
				PaymentMethod.CREDIT_CARD,
				PaymentStatus.COMPLETED,
				"Initial charge"
		);
		ReflectionTestUtils.setField(original, "id", 60L);

		when(paymentRepository.existsByTransactionReference("REF-1")).thenReturn(false);
		when(paymentRepository.findById(60L)).thenReturn(Optional.of(original));
		when(paymentRepository.findByOriginalPaymentId(60L)).thenReturn(Collections.emptyList());
		when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
			Payment saved = invocation.getArgument(0);
			ReflectionTestUtils.setField(saved, "id", 61L);
			return saved;
		});

		RefundRequest refundRequest = new RefundRequest(
				"REF-1", new BigDecimal("150.00"), PaymentMethod.CREDIT_CARD, "Partial refund");

		PaymentResponse response = paymentService.refundPayment(60L, refundRequest);

		assertEquals(61L, response.getId());
		assertEquals(PaymentStatus.REFUNDED, response.getStatus());
		assertEquals(60L, response.getOriginalPaymentId());
		assertEquals("TXN-ORIG-1", response.getOriginalTransactionReference());
		assertEquals(PaymentStatus.COMPLETED, original.getStatus());
	}

	@Test
	void refundPayment_exceedingOriginalAmount_throwsInvalidPaymentException() {
		Booking booking = buildBooking(1L, new BigDecimal("200.00"), 2, BookingStatus.CONFIRMED);
		Payment original = new Payment(
				"TXN-ORIG-2",
				booking,
				new BigDecimal("200.00"),
				LocalDateTime.now().minusDays(1),
				PaymentMethod.CREDIT_CARD,
				PaymentStatus.COMPLETED,
				"Initial charge"
		);
		ReflectionTestUtils.setField(original, "id", 70L);

		Payment priorRefund = new Payment(
				"REF-PRIOR",
				booking,
				new BigDecimal("150.00"),
				LocalDateTime.now().minusHours(2),
				PaymentMethod.CREDIT_CARD,
				PaymentStatus.REFUNDED,
				"Prior refund"
		);
		priorRefund.setOriginalPayment(original);
		ReflectionTestUtils.setField(priorRefund, "id", 71L);

		when(paymentRepository.existsByTransactionReference("REF-OVER")).thenReturn(false);
		when(paymentRepository.findById(70L)).thenReturn(Optional.of(original));
		when(paymentRepository.findByOriginalPaymentId(70L)).thenReturn(List.of(priorRefund));

		RefundRequest refundRequest = new RefundRequest(
				"REF-OVER", new BigDecimal("60.00"), null, "Exceeds remaining");

		assertThrows(InvalidPaymentException.class, () -> paymentService.refundPayment(70L, refundRequest));
	}

	private Booking buildBooking(Long id, BigDecimal pricePerNight, int nights, BookingStatus status) {
		Customer customer = new Customer("John", "Smith", "john@example.com", "+1 555-987-6543", "ID-200", "456 Oak Ave");
		ReflectionTestUtils.setField(customer, "id", 11L);
		Room room = new Room("401", RoomType.SUITE, pricePerNight, RoomStatus.AVAILABLE, 4, 4, "Suite");
		ReflectionTestUtils.setField(room, "id", 21L);
		Booking booking = new Booking(
				"BK-PAY-1",
				customer,
				room,
				LocalDate.of(2026, 12, 15),
				LocalDate.of(2026, 12, 15 + nights),
				2,
				status
		);
		ReflectionTestUtils.setField(booking, "id", id);
		return booking;
	}
}
