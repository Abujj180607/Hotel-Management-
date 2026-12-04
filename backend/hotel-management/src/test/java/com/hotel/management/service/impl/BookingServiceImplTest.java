package com.hotel.management.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.hotel.management.dto.BookingRequest;
import com.hotel.management.dto.BookingResponse;
import com.hotel.management.entity.Booking;
import com.hotel.management.entity.Customer;
import com.hotel.management.entity.Payment;
import com.hotel.management.entity.Room;
import com.hotel.management.enums.BookingStatus;
import com.hotel.management.enums.RoomStatus;
import com.hotel.management.enums.RoomType;
import com.hotel.management.exception.InvalidBookingException;
import com.hotel.management.exception.RoomNotAvailableException;
import com.hotel.management.repository.BookingRepository;
import com.hotel.management.repository.CustomerRepository;
import com.hotel.management.repository.EmployeeRepository;
import com.hotel.management.repository.PaymentRepository;
import com.hotel.management.repository.RoomRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BookingServiceImplTest {

	@Mock
	private BookingRepository bookingRepository;

	@Mock
	private CustomerRepository customerRepository;

	@Mock
	private RoomRepository roomRepository;

	@Mock
	private EmployeeRepository employeeRepository;

	@Mock
	private PaymentRepository paymentRepository;

	@InjectMocks
	private BookingServiceImpl bookingService;

	@Test
	void createBooking_calculatesTotalFromNightsAndRoomPrice() {
		Customer customer = buildCustomer(10L);
		Room room = buildRoom(20L, new BigDecimal("125.50"), 2, RoomStatus.AVAILABLE);

		when(customerRepository.findById(10L)).thenReturn(Optional.of(customer));
		when(roomRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(room));
		when(bookingRepository.existsOverlappingBooking(any(), any(), any(), any())).thenReturn(false);
		when(bookingRepository.existsByBookingReference("BK-TEST-001")).thenReturn(false);
		when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> {
			Booking saved = invocation.getArgument(0);
			ReflectionTestUtils.setField(saved, "id", 100L);
			return saved;
		});

		BookingRequest request = new BookingRequest(
				"BK-TEST-001",
				10L,
				20L,
				null,
				LocalDate.of(2026, 12, 10),
				LocalDate.of(2026, 12, 13),
				2,
				"Late check-in"
		);

		BookingResponse response = bookingService.createBooking(request);

		assertEquals(100L, response.getId());
		assertEquals(new BigDecimal("376.50"), response.getTotalAmount());
		assertEquals(BookingStatus.CONFIRMED, response.getStatus());
	}

	@Test
	void createBooking_overlappingDates_throwsRoomNotAvailableException() {
		Customer customer = buildCustomer(10L);
		Room room = buildRoom(20L, new BigDecimal("125.50"), 2, RoomStatus.AVAILABLE);

		when(customerRepository.findById(10L)).thenReturn(Optional.of(customer));
		when(roomRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(room));
		when(bookingRepository.existsOverlappingBooking(any(), any(), any(), any())).thenReturn(true);

		BookingRequest request = new BookingRequest(
				"BK-TEST-002",
				10L,
				20L,
				null,
				LocalDate.of(2026, 12, 10),
				LocalDate.of(2026, 12, 12),
				2,
				null
		);

		assertThrows(RoomNotAvailableException.class, () -> bookingService.createBooking(request));
	}

	@Test
	void createBooking_exceedingRoomCapacity_throwsInvalidBookingException() {
		Customer customer = buildCustomer(10L);
		Room room = buildRoom(20L, new BigDecimal("125.50"), 2, RoomStatus.AVAILABLE);

		when(customerRepository.findById(10L)).thenReturn(Optional.of(customer));
		when(roomRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(room));

		BookingRequest request = new BookingRequest(
				"BK-TEST-003",
				10L,
				20L,
				null,
				LocalDate.of(2026, 12, 10),
				LocalDate.of(2026, 12, 12),
				3,
				null
		);

		assertThrows(InvalidBookingException.class, () -> bookingService.createBooking(request));
	}

	@Test
	void cancelBooking_marksCancelledWithoutDeletingRecord() {
		Customer customer = buildCustomer(10L);
		Room room = buildRoom(20L, new BigDecimal("100.00"), 2, RoomStatus.AVAILABLE);
		Booking booking = new Booking(
				"BK-TEST-004",
				customer,
				room,
				LocalDate.of(2026, 12, 10),
				LocalDate.of(2026, 12, 12),
				2,
				BookingStatus.CONFIRMED
		);
		ReflectionTestUtils.setField(booking, "id", 104L);

		when(bookingRepository.findById(104L)).thenReturn(Optional.of(booking));
		when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

		BookingResponse response = bookingService.cancelBooking(104L);

		assertEquals(BookingStatus.CANCELLED, response.getStatus());
		assertEquals(new BigDecimal("200.00"), response.getTotalAmount());
	}

	@Test
	void deleteBooking_withPayments_throwsInvalidBookingException() {
		Customer customer = buildCustomer(10L);
		Room room = buildRoom(20L, new BigDecimal("100.00"), 2, RoomStatus.AVAILABLE);
		Booking booking = new Booking(
				"BK-TEST-005",
				customer,
				room,
				LocalDate.of(2026, 12, 10),
				LocalDate.of(2026, 12, 12),
				2,
				BookingStatus.CANCELLED
		);
		ReflectionTestUtils.setField(booking, "id", 105L);

		when(bookingRepository.findById(105L)).thenReturn(Optional.of(booking));
		when(paymentRepository.findByBookingId(105L)).thenReturn(List.of(org.mockito.Mockito.mock(Payment.class)));

		assertThrows(InvalidBookingException.class, () -> bookingService.deleteBooking(105L));
	}

	private Customer buildCustomer(Long id) {
		Customer customer = new Customer("Jane", "Doe", "jane@example.com", "+1 555-123-4567", "ID-100", "123 Main St");
		ReflectionTestUtils.setField(customer, "id", id);
		return customer;
	}

	private Room buildRoom(Long id, BigDecimal price, int capacity, RoomStatus status) {
		Room room = new Room("301", RoomType.DOUBLE, price, status, 3, capacity, "Standard double");
		ReflectionTestUtils.setField(room, "id", id);
		return room;
	}
}
