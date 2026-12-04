package com.hotel.management.controller;

import com.hotel.management.dto.BookingRequest;
import com.hotel.management.dto.BookingRescheduleRequest;
import com.hotel.management.dto.BookingResponse;
import com.hotel.management.dto.RoomAvailabilityResponse;
import com.hotel.management.enums.BookingStatus;
import com.hotel.management.security.OwnershipService;
import com.hotel.management.service.BookingService;
import com.hotel.management.service.RoomService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

	private final BookingService bookingService;
	private final RoomService roomService;
	private final OwnershipService ownershipService;

	public BookingController(
			BookingService bookingService,
			RoomService roomService,
			OwnershipService ownershipService) {
		this.bookingService = bookingService;
		this.roomService = roomService;
		this.ownershipService = ownershipService;
	}

	@GetMapping
	public ResponseEntity<List<BookingResponse>> getAllBookings() {
		return ResponseEntity.ok(bookingService.getAllBookings());
	}

	@GetMapping("/{id}")
	public ResponseEntity<BookingResponse> getBookingById(@PathVariable Long id) {
		ownershipService.assertCanAccessBooking(id);
		return ResponseEntity.ok(bookingService.getBookingById(id));
	}

	@GetMapping("/reference/{bookingReference}")
	public ResponseEntity<BookingResponse> getBookingByReference(@PathVariable String bookingReference) {
		return ResponseEntity.ok(bookingService.getBookingByReference(bookingReference));
	}

	@GetMapping("/customer/{customerId}")
	public ResponseEntity<List<BookingResponse>> getBookingsByCustomer(
			@PathVariable Long customerId,
			@RequestParam(required = false) BookingStatus status) {
		ownershipService.assertCanAccessCustomer(customerId);
		if (status != null) {
			return ResponseEntity.ok(bookingService.getBookingsByCustomerAndStatus(customerId, status));
		}
		return ResponseEntity.ok(bookingService.getBookingsByCustomer(customerId));
	}

	@GetMapping("/availability")
	public ResponseEntity<RoomAvailabilityResponse> checkRoomAvailability(
			@RequestParam Long roomId,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkInDate,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOutDate) {
		boolean available = roomService.isRoomAvailable(roomId, checkInDate, checkOutDate);
		return ResponseEntity.ok(new RoomAvailabilityResponse(roomId, checkInDate, checkOutDate, available));
	}

	@PostMapping
	public ResponseEntity<BookingResponse> createBooking(@Valid @RequestBody BookingRequest request) {
		ownershipService.assertCanAccessCustomer(request.getCustomerId());
		BookingResponse created = bookingService.createBooking(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(created);
	}

	@PutMapping("/{id}/reschedule")
	public ResponseEntity<BookingResponse> rescheduleBooking(
			@PathVariable Long id,
			@Valid @RequestBody BookingRescheduleRequest request) {
		ownershipService.assertCanAccessBooking(id);
		return ResponseEntity.ok(bookingService.rescheduleBooking(id, request));
	}

	@PatchMapping("/{id}/cancel")
	public ResponseEntity<BookingResponse> cancelBooking(@PathVariable Long id) {
		ownershipService.assertCanAccessBooking(id);
		return ResponseEntity.ok(bookingService.cancelBooking(id));
	}
}
