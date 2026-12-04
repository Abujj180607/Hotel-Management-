package com.hotel.management.service.impl;

import com.hotel.management.dto.BookingRequest;
import com.hotel.management.dto.BookingRescheduleRequest;
import com.hotel.management.dto.BookingResponse;
import com.hotel.management.entity.Booking;
import com.hotel.management.entity.Customer;
import com.hotel.management.entity.Employee;
import com.hotel.management.entity.Room;
import com.hotel.management.enums.BookingStatus;
import com.hotel.management.enums.RoomStatus;
import com.hotel.management.exception.DuplicateResourceException;
import com.hotel.management.exception.InvalidBookingException;
import com.hotel.management.exception.ResourceNotFoundException;
import com.hotel.management.exception.RoomNotAvailableException;
import com.hotel.management.exception.ValidationException;
import com.hotel.management.repository.BookingRepository;
import com.hotel.management.repository.CustomerRepository;
import com.hotel.management.repository.EmployeeRepository;
import com.hotel.management.repository.PaymentRepository;
import com.hotel.management.repository.RoomRepository;
import com.hotel.management.service.BookingService;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class BookingServiceImpl extends AbstractBaseService implements BookingService {

	private final BookingRepository bookingRepository;
	private final CustomerRepository customerRepository;
	private final RoomRepository roomRepository;
	private final EmployeeRepository employeeRepository;
	private final PaymentRepository paymentRepository;

	public BookingServiceImpl(
			BookingRepository bookingRepository,
			CustomerRepository customerRepository,
			RoomRepository roomRepository,
			EmployeeRepository employeeRepository,
			PaymentRepository paymentRepository) {
		this.bookingRepository = bookingRepository;
		this.customerRepository = customerRepository;
		this.roomRepository = roomRepository;
		this.employeeRepository = employeeRepository;
		this.paymentRepository = paymentRepository;
	}

	@Override
	@Transactional
	public BookingResponse createBooking(BookingRequest request) {
		validateRequest(request);
		validateDateRange(request.getCheckInDate(), request.getCheckOutDate());

		Customer customer = customerRepository.findById(request.getCustomerId())
				.orElseThrow(() -> new ResourceNotFoundException("Customer not found with ID: " + request.getCustomerId()));

		Room room = roomRepository.findByIdForUpdate(request.getRoomId())
				.orElseThrow(() -> new ResourceNotFoundException("Room not found with ID: " + request.getRoomId()));

		validateRoomAndCapacity(room, request.getNumberOfGuests());

		boolean overlaps = bookingRepository.existsOverlappingBooking(
				room.getId(),
				request.getCheckInDate(),
				request.getCheckOutDate(),
				BLOCKING_BOOKING_STATUSES
		);
		if (overlaps) {
			throw new RoomNotAvailableException(
					"Room " + room.getRoomNumber() + " is already booked for the requested dates");
		}

		Employee handledBy = null;
		if (request.getHandledByEmployeeId() != null) {
			requirePositiveId(request.getHandledByEmployeeId(), "Employee ID");
			handledBy = employeeRepository.findById(request.getHandledByEmployeeId())
					.orElseThrow(() -> new ResourceNotFoundException(
							"Employee not found with ID: " + request.getHandledByEmployeeId()));
		}

		String bookingReference = resolveBookingReference(request.getBookingReference());
		Booking booking = new Booking(
				bookingReference,
				customer,
				room,
				request.getCheckInDate(),
				request.getCheckOutDate(),
				request.getNumberOfGuests(),
				BookingStatus.CONFIRMED
		);
		booking.setHandledBy(handledBy);
		booking.setSpecialRequests(normalizeOptional(request.getSpecialRequests()));

		return toResponse(bookingRepository.save(booking));
	}

	@Override
	public BookingResponse getBookingById(Long id) {
		requirePositiveId(id, "Booking ID");
		return toResponse(findBookingOrThrow(id));
	}

	@Override
	public BookingResponse getBookingByReference(String bookingReference) {
		String normalized = requireNonBlank(bookingReference, "Booking reference");
		Booking booking = bookingRepository.findByBookingReference(normalized)
				.orElseThrow(() -> new ResourceNotFoundException(
						"Booking not found with reference: " + normalized));
		return toResponse(booking);
	}

	@Override
	public List<BookingResponse> getAllBookings() {
		return bookingRepository.findAll().stream()
				.map(this::toResponse)
				.toList();
	}

	@Override
	public List<BookingResponse> getBookingsByCustomer(Long customerId) {
		requirePositiveId(customerId, "Customer ID");
		return bookingRepository.findByCustomerId(customerId).stream()
				.map(this::toResponse)
				.toList();
	}

	@Override
	public List<BookingResponse> getBookingsByCustomerAndStatus(Long customerId, BookingStatus status) {
		requirePositiveId(customerId, "Customer ID");
		if (status == null) {
			throw new ValidationException("Booking status is required");
		}
		return bookingRepository.findByCustomerIdAndStatus(customerId, status).stream()
				.map(this::toResponse)
				.toList();
	}

	@Override
	@Transactional
	public BookingResponse rescheduleBooking(Long bookingId, BookingRescheduleRequest request) {
		requirePositiveId(bookingId, "Booking ID");
		validateRequest(request);
		validateDateRange(request.getCheckInDate(), request.getCheckOutDate());

		Booking booking = findBookingOrThrow(bookingId);
		if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.CHECKED_OUT) {
			throw new InvalidBookingException(
					"Cannot reschedule a booking with status: " + booking.getStatus());
		}

		Long targetRoomId = request.getRoomId() != null ? request.getRoomId() : booking.getRoom().getId();
		Room targetRoom = roomRepository.findByIdForUpdate(targetRoomId)
				.orElseThrow(() -> new ResourceNotFoundException("Room not found with ID: " + targetRoomId));

		int targetGuests = request.getNumberOfGuests() != null
				? request.getNumberOfGuests()
				: booking.getNumberOfGuests();
		validateRoomAndCapacity(targetRoom, targetGuests);

		boolean overlaps = bookingRepository.existsOverlappingBookingExcludingId(
				targetRoom.getId(),
				booking.getId(),
				request.getCheckInDate(),
				request.getCheckOutDate(),
				BLOCKING_BOOKING_STATUSES
		);
		if (overlaps) {
			throw new RoomNotAvailableException(
					"Room " + targetRoom.getRoomNumber() + " is already booked for the requested dates");
		}

		if (!targetRoom.getId().equals(booking.getRoom().getId())) {
			booking.setRoom(targetRoom);
		}
		booking.setNumberOfGuests(targetGuests);
		booking.reschedule(request.getCheckInDate(), request.getCheckOutDate());
		if (request.getSpecialRequests() != null) {
			booking.setSpecialRequests(normalizeOptional(request.getSpecialRequests()));
		}
		return toResponse(bookingRepository.save(booking));
	}

	@Override
	@Transactional
	public BookingResponse checkInBooking(Long bookingId) {
		requirePositiveId(bookingId, "Booking ID");
		Booking booking = findBookingOrThrow(bookingId);
		if (booking.getStatus() != BookingStatus.CONFIRMED && booking.getStatus() != BookingStatus.PENDING) {
			throw new InvalidBookingException(
					"Only pending or confirmed bookings can be checked in; current status: " + booking.getStatus());
		}
		booking.setStatus(BookingStatus.CHECKED_IN);
		booking.getRoom().setStatus(RoomStatus.OCCUPIED);
		return toResponse(bookingRepository.save(booking));
	}

	@Override
	@Transactional
	public BookingResponse checkOutBooking(Long bookingId) {
		requirePositiveId(bookingId, "Booking ID");
		Booking booking = findBookingOrThrow(bookingId);
		if (booking.getStatus() != BookingStatus.CHECKED_IN) {
			throw new InvalidBookingException(
					"Only checked-in bookings can be checked out; current status: " + booking.getStatus());
		}
		booking.setStatus(BookingStatus.CHECKED_OUT);
		if (booking.getRoom().getStatus() == RoomStatus.OCCUPIED) {
			booking.getRoom().setStatus(RoomStatus.AVAILABLE);
		}
		return toResponse(bookingRepository.save(booking));
	}

	@Override
	@Transactional
	public BookingResponse cancelBooking(Long bookingId) {
		requirePositiveId(bookingId, "Booking ID");
		Booking booking = findBookingOrThrow(bookingId);
		if (booking.getStatus() == BookingStatus.CANCELLED) {
			throw new InvalidBookingException("Booking is already cancelled");
		}
		if (booking.getStatus() == BookingStatus.CHECKED_OUT) {
			throw new InvalidBookingException("Completed checked-out bookings cannot be cancelled");
		}
		if (booking.getStatus() == BookingStatus.CHECKED_IN) {
			throw new InvalidBookingException("Checked-in bookings cannot be cancelled; perform check-out instead");
		}
		booking.setStatus(BookingStatus.CANCELLED);
		if (booking.getRoom().getStatus() == RoomStatus.RESERVED) {
			booking.getRoom().setStatus(RoomStatus.AVAILABLE);
		}
		return toResponse(bookingRepository.save(booking));
	}

	@Override
	@Transactional
	public void deleteBooking(Long bookingId) {
		requirePositiveId(bookingId, "Booking ID");
		Booking booking = findBookingOrThrow(bookingId);
		if (!paymentRepository.findByBookingId(bookingId).isEmpty()) {
			throw new InvalidBookingException(
					"Cannot delete booking with payment history; cancel the booking instead");
		}
		if (booking.getStatus() != BookingStatus.CANCELLED) {
			throw new InvalidBookingException(
					"Only cancelled bookings without payment history can be deleted; cancel the booking first");
		}
		bookingRepository.delete(booking);
	}

	private void validateRoomAndCapacity(Room room, Integer numberOfGuests) {
		if (room.getStatus() == RoomStatus.MAINTENANCE) {
			throw new RoomNotAvailableException("Room " + room.getRoomNumber() + " is currently under maintenance");
		}
		if (numberOfGuests == null || numberOfGuests < 1) {
			throw new InvalidBookingException("Number of guests must be at least 1");
		}
		if (numberOfGuests > room.getCapacity()) {
			throw new InvalidBookingException(
					"Number of guests (" + numberOfGuests + ") exceeds room capacity (" + room.getCapacity() + ")");
		}
	}

	private String resolveBookingReference(String requestedReference) {
		String normalized = normalizeOptional(requestedReference);
		if (normalized != null) {
			if (bookingRepository.existsByBookingReference(normalized)) {
				throw new DuplicateResourceException("Booking reference already exists: " + normalized);
			}
			return normalized;
		}
		String generated;
		do {
			generated = "BK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
		} while (bookingRepository.existsByBookingReference(generated));
		return generated;
	}

	private Booking findBookingOrThrow(Long id) {
		return bookingRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Booking not found with ID: " + id));
	}

	private BookingResponse toResponse(Booking booking) {
		Customer customer = booking.getCustomer();
		Room room = booking.getRoom();
		Employee handledBy = booking.getHandledBy();
		return new BookingResponse(
				booking.getId(),
				booking.getBookingReference(),
				customer.getId(),
				customer.getFullName(),
				room.getId(),
				room.getRoomNumber(),
				room.getRoomType(),
				handledBy != null ? handledBy.getId() : null,
				booking.getCheckInDate(),
				booking.getCheckOutDate(),
				booking.getNumberOfGuests(),
				booking.getTotalAmount(),
				booking.getStatus(),
				booking.getSpecialRequests(),
				booking.getCreatedAt(),
				booking.getUpdatedAt()
		);
	}
}
