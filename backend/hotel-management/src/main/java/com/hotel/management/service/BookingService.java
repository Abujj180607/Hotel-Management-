package com.hotel.management.service;

import com.hotel.management.dto.BookingRequest;
import com.hotel.management.dto.BookingRescheduleRequest;
import com.hotel.management.dto.BookingResponse;
import com.hotel.management.enums.BookingStatus;
import java.util.List;

public interface BookingService {

	BookingResponse createBooking(BookingRequest request);

	BookingResponse getBookingById(Long id);

	BookingResponse getBookingByReference(String bookingReference);

	List<BookingResponse> getAllBookings();

	List<BookingResponse> getBookingsByCustomer(Long customerId);

	List<BookingResponse> getBookingsByCustomerAndStatus(Long customerId, BookingStatus status);

	BookingResponse rescheduleBooking(Long bookingId, BookingRescheduleRequest request);

	BookingResponse checkInBooking(Long bookingId);

	BookingResponse checkOutBooking(Long bookingId);

	BookingResponse cancelBooking(Long bookingId);

	void deleteBooking(Long bookingId);
}
