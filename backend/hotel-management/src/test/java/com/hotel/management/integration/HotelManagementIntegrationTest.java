package com.hotel.management.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hotel.management.dto.BookingRequest;
import com.hotel.management.dto.BookingResponse;
import com.hotel.management.dto.CustomerRequest;
import com.hotel.management.dto.CustomerResponse;
import com.hotel.management.dto.EmployeeRequest;
import com.hotel.management.dto.EmployeeResponse;
import com.hotel.management.dto.PaymentRequest;
import com.hotel.management.dto.PaymentResponse;
import com.hotel.management.dto.RefundRequest;
import com.hotel.management.dto.RoomRequest;
import com.hotel.management.dto.RoomResponse;
import com.hotel.management.dto.UserRequest;
import com.hotel.management.dto.UserResponse;
import com.hotel.management.enums.BookingStatus;
import com.hotel.management.enums.EmployeeRole;
import com.hotel.management.enums.PaymentMethod;
import com.hotel.management.enums.PaymentStatus;
import com.hotel.management.enums.RoomStatus;
import com.hotel.management.enums.RoomType;
import com.hotel.management.enums.UserRole;
import com.hotel.management.exception.DuplicateResourceException;
import com.hotel.management.exception.InvalidBookingException;
import com.hotel.management.exception.InvalidPaymentException;
import com.hotel.management.exception.ResourceNotFoundException;
import com.hotel.management.exception.RoomNotAvailableException;
import com.hotel.management.service.BookingService;
import com.hotel.management.service.CustomerService;
import com.hotel.management.service.EmployeeService;
import com.hotel.management.service.PaymentService;
import com.hotel.management.service.RoomService;
import com.hotel.management.service.UserService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class HotelManagementIntegrationTest {

	@Autowired
	private RoomService roomService;

	@Autowired
	private CustomerService customerService;

	@Autowired
	private EmployeeService employeeService;

	@Autowired
	private UserService userService;

	@Autowired
	private BookingService bookingService;

	@Autowired
	private PaymentService paymentService;

	@Test
	void roomCrud_worksEndToEndWithMySql() {
		RoomResponse created = roomService.createRoom(new RoomRequest(
				"INT-101", RoomType.DELUXE, new BigDecimal("180.00"), RoomStatus.AVAILABLE, 1, 2, "Corner room"));
		assertNotNull(created.getId());

		RoomResponse fetched = roomService.getRoomByRoomNumber("INT-101");
		assertEquals(created.getId(), fetched.getId());

		List<RoomResponse> matching = roomService.getRoomsByTypeAndStatus(RoomType.DELUXE, RoomStatus.AVAILABLE);
		assertTrue(matching.stream().anyMatch(r -> r.getId().equals(created.getId())));

		RoomResponse updated = roomService.updateRoom(created.getId(), new RoomRequest(
				"INT-101", RoomType.DELUXE, new BigDecimal("210.00"), RoomStatus.AVAILABLE, 1, 3, "Upgraded room"));
		assertEquals(new BigDecimal("210.00"), updated.getPricePerNight());
		assertEquals(3, updated.getCapacity());

		roomService.deleteRoom(created.getId());
		assertThrows(ResourceNotFoundException.class, () -> roomService.getRoomById(created.getId()));
	}

	@Test
	void customerCrud_worksEndToEndWithMySql() {
		CustomerResponse created = customerService.createCustomer(new CustomerRequest(
				"Alice", "Johnson", "alice.int@example.com", "+1 555-222-3344", "PASS-INT-01", "78 Pine Rd", null));
		assertNotNull(created.getId());
		assertEquals("Alice Johnson", created.getFullName());

		CustomerResponse byEmailAndPhone = customerService.getCustomerByEmailAndPhone(
				"alice.int@example.com", "+1 555-222-3344");
		assertEquals(created.getId(), byEmailAndPhone.getId());

		CustomerResponse updated = customerService.updateCustomer(created.getId(), new CustomerRequest(
				"Alice", "Williams", "alice.int@example.com", "+1 555-222-9999", "PASS-INT-01", "90 Maple Rd", null));
		assertEquals("Williams", updated.getLastName());

		customerService.deleteCustomer(created.getId());
		assertThrows(ResourceNotFoundException.class, () -> customerService.getCustomerById(created.getId()));
	}

	@Test
	void bookingLifecycle_preventsOverlapsPreservesHistoricalPriceAndHandlesCancellation() {
		RoomResponse room = roomService.createRoom(new RoomRequest(
				"INT-201", RoomType.DOUBLE, new BigDecimal("150.00"), RoomStatus.AVAILABLE, 2, 2, "Garden view"));
		CustomerResponse customer = customerService.createCustomer(new CustomerRequest(
				"Bob", "Martin", "bob.int@example.com", "+1 555-333-4455", "PASS-INT-02", "12 Elm St", null));

		LocalDate checkIn = LocalDate.of(2027, 1, 10);
		LocalDate checkOut = LocalDate.of(2027, 1, 13);

		assertTrue(roomService.isRoomAvailable(room.getId(), checkIn, checkOut));

		BookingResponse booking = bookingService.createBooking(new BookingRequest(
				"BK-INT-001", customer.getId(), room.getId(), null, checkIn, checkOut, 2, "Quiet floor"));
		assertEquals(new BigDecimal("450.00"), booking.getTotalAmount());
		assertEquals(BookingStatus.CONFIRMED, booking.getStatus());

		assertFalse(roomService.isRoomAvailable(room.getId(), LocalDate.of(2027, 1, 11), LocalDate.of(2027, 1, 14)));
		assertTrue(roomService.findAvailableRooms(LocalDate.of(2027, 1, 11), LocalDate.of(2027, 1, 14), 2)
				.stream().noneMatch(r -> r.getId().equals(room.getId())));

		// Overlapping booking must be rejected
		assertThrows(RoomNotAvailableException.class, () -> bookingService.createBooking(new BookingRequest(
				"BK-INT-002", customer.getId(), room.getId(), null,
				LocalDate.of(2027, 1, 11), LocalDate.of(2027, 1, 14), 1, null)));

		// Adjacent checkout == checkin date must be allowed
		BookingResponse adjacent = bookingService.createBooking(new BookingRequest(
				"BK-INT-003", customer.getId(), room.getId(), null,
				LocalDate.of(2027, 1, 13), LocalDate.of(2027, 1, 15), 1, null));
		assertEquals(new BigDecimal("300.00"), adjacent.getTotalAmount());

		// Updating room price later must NOT change historical booking total
		roomService.updateRoom(room.getId(), new RoomRequest(
				"INT-201", RoomType.DOUBLE, new BigDecimal("250.00"), RoomStatus.AVAILABLE, 2, 2, "Garden view"));
		BookingResponse historical = bookingService.getBookingByReference("BK-INT-001");
		assertEquals(new BigDecimal("450.00"), historical.getTotalAmount());

		// Cancelling booking preserves historical record and frees room availability
		BookingResponse cancelled = bookingService.cancelBooking(booking.getId());
		assertEquals(BookingStatus.CANCELLED, cancelled.getStatus());
		assertTrue(roomService.isRoomAvailable(room.getId(), checkIn, checkOut));

		List<BookingResponse> cancelledList = bookingService.getBookingsByCustomerAndStatus(
				customer.getId(), BookingStatus.CANCELLED);
		assertEquals(1, cancelledList.size());
	}

	@Test
	void paymentAndRefundWorkflow_preventsDuplicateTransactionsAndPreservesOriginalPayment() {
		UserResponse user = userService.createUser(new UserRequest(
				"staff_int", "StrongPass123", UserRole.STAFF, true));
		EmployeeResponse employee = employeeService.createEmployee(new EmployeeRequest(
				"Cara", "Lee", "cara.int@example.com", "+1 555-444-5566",
				"EMP-INT-01", EmployeeRole.RECEPTIONIST, new BigDecimal("42000.00"),
				LocalDate.of(2026, 1, 15), true, user.getId()));
		assertEquals(user.getId(), employee.getUserId());

		RoomResponse room = roomService.createRoom(new RoomRequest(
				"INT-301", RoomType.SUITE, new BigDecimal("300.00"), RoomStatus.AVAILABLE, 3, 4, "Penthouse suite"));
		CustomerResponse customer = customerService.createCustomer(new CustomerRequest(
				"David", "Kim", "david.int@example.com", "+1 555-777-8899", "PASS-INT-03", "55 Lake Dr", null));

		BookingResponse booking = bookingService.createBooking(new BookingRequest(
				"BK-INT-PAY", customer.getId(), room.getId(), employee.getId(),
				LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 3), 2, null));
		assertEquals(new BigDecimal("600.00"), booking.getTotalAmount());

		PaymentResponse payment = paymentService.recordPayment(new PaymentRequest(
				booking.getId(), "TXN-INT-100", new BigDecimal("600.00"),
				PaymentMethod.CREDIT_CARD, PaymentStatus.COMPLETED, "Paid at desk"));
		assertEquals(PaymentStatus.COMPLETED, payment.getStatus());

		// Duplicate transaction reference must be rejected
		assertThrows(DuplicateResourceException.class, () -> paymentService.recordPayment(new PaymentRequest(
				booking.getId(), "TXN-INT-100", new BigDecimal("50.00"),
				PaymentMethod.CASH, PaymentStatus.COMPLETED, null)));

		// Partial refund creates traceable refund entry while keeping original COMPLETED record intact
		PaymentResponse refund = paymentService.refundPayment(payment.getId(), new RefundRequest(
				"REF-INT-100", new BigDecimal("200.00"), PaymentMethod.CREDIT_CARD, "Early checkout credit"));
		assertEquals(PaymentStatus.REFUNDED, refund.getStatus());
		assertEquals(payment.getId(), refund.getOriginalPaymentId());
		assertEquals("TXN-INT-100", refund.getOriginalTransactionReference());

		PaymentResponse originalAfterRefund = paymentService.getPaymentById(payment.getId());
		assertEquals(PaymentStatus.COMPLETED, originalAfterRefund.getStatus());

		// Refund exceeding remaining refundable amount (400.00 left) must fail
		assertThrows(InvalidPaymentException.class, () -> paymentService.refundPayment(payment.getId(), new RefundRequest(
				"REF-INT-OVER", new BigDecimal("450.00"), null, "Too high")));

		// Cancelling/deleting a booking with payment history must not delete payments
		assertThrows(InvalidBookingException.class, () -> bookingService.deleteBooking(booking.getId()));
		assertEquals(2, paymentService.getPaymentsByBooking(booking.getId()).size());
	}
}
