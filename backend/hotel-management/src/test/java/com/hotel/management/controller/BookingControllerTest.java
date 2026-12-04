package com.hotel.management.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hotel.management.dto.BookingRequest;
import com.hotel.management.dto.BookingRescheduleRequest;
import com.hotel.management.dto.BookingResponse;
import com.hotel.management.enums.BookingStatus;
import com.hotel.management.enums.RoomType;
import com.hotel.management.exception.InvalidBookingException;
import com.hotel.management.exception.ResourceNotFoundException;
import com.hotel.management.exception.RoomNotAvailableException;
import com.hotel.management.security.OwnershipService;
import com.hotel.management.service.BookingService;
import com.hotel.management.service.RoomService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BookingController.class)
@WithMockUser(roles = "ADMIN")
class BookingControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private BookingService bookingService;

	@MockitoBean
	private RoomService roomService;

	@MockitoBean
	private OwnershipService ownershipService;

	private BookingResponse sampleBooking(BookingStatus status) {
		LocalDateTime now = LocalDateTime.of(2026, 12, 1, 10, 0);
		return new BookingResponse(
				10L,
				"BK-1001",
				1L,
				"Alice Johnson",
				2L,
				"201",
				RoomType.DOUBLE,
				null,
				LocalDate.of(2027, 3, 10),
				LocalDate.of(2027, 3, 13),
				2,
				new BigDecimal("450.00"),
				status,
				"Late check-in",
				now,
				now
		);
	}

	@Test
	void getAllBookings_returnsList() throws Exception {
		when(bookingService.getAllBookings()).thenReturn(List.of(sampleBooking(BookingStatus.CONFIRMED)));

		mockMvc.perform(get("/api/bookings"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(10))
				.andExpect(jsonPath("$[0].bookingReference").value("BK-1001"))
				.andExpect(jsonPath("$[0].totalAmount").value(450.00))
				.andExpect(jsonPath("$[0].status").value("CONFIRMED"));
	}

	@Test
	void getBookingById_whenNotFound_returns404() throws Exception {
		when(bookingService.getBookingById(999L))
				.thenThrow(new ResourceNotFoundException("Booking not found with ID: 999"));

		mockMvc.perform(get("/api/bookings/999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.message").value("Booking not found with ID: 999"));
	}

	@Test
	void getBookingByReference_returnsBooking() throws Exception {
		when(bookingService.getBookingByReference("BK-1001"))
				.thenReturn(sampleBooking(BookingStatus.CONFIRMED));

		mockMvc.perform(get("/api/bookings/reference/BK-1001"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(10))
				.andExpect(jsonPath("$.bookingReference").value("BK-1001"));
	}

	@Test
	void getBookingsByCustomer_returnsCustomerBookings() throws Exception {
		when(bookingService.getBookingsByCustomer(1L))
				.thenReturn(List.of(sampleBooking(BookingStatus.CONFIRMED)));

		mockMvc.perform(get("/api/bookings/customer/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].customerId").value(1));
	}

	@Test
	void getBookingsByCustomerWithStatus_returnsFilteredBookings() throws Exception {
		when(bookingService.getBookingsByCustomerAndStatus(1L, BookingStatus.CANCELLED))
				.thenReturn(List.of(sampleBooking(BookingStatus.CANCELLED)));

		mockMvc.perform(get("/api/bookings/customer/1").param("status", "CANCELLED"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].status").value("CANCELLED"));
	}

	@Test
	void checkRoomAvailability_returnsAvailabilityDto() throws Exception {
		LocalDate checkIn = LocalDate.of(2027, 3, 10);
		LocalDate checkOut = LocalDate.of(2027, 3, 13);
		when(roomService.isRoomAvailable(2L, checkIn, checkOut)).thenReturn(true);

		mockMvc.perform(get("/api/bookings/availability")
						.param("roomId", "2")
						.param("checkInDate", "2027-03-10")
						.param("checkOutDate", "2027-03-13"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.roomId").value(2))
				.andExpect(jsonPath("$.checkInDate").value("2027-03-10"))
				.andExpect(jsonPath("$.checkOutDate").value("2027-03-13"))
				.andExpect(jsonPath("$.available").value(true));
	}

	@Test
	void createBooking_withValidPayload_returns201() throws Exception {
		when(bookingService.createBooking(any(BookingRequest.class)))
				.thenReturn(sampleBooking(BookingStatus.CONFIRMED));

		String payload = """
				{
				  "bookingReference": "BK-1001",
				  "customerId": 1,
				  "roomId": 2,
				  "checkInDate": "2027-03-10",
				  "checkOutDate": "2027-03-13",
				  "numberOfGuests": 2,
				  "specialRequests": "Late check-in"
				}
				""";

		mockMvc.perform(post("/api/bookings")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(10))
				.andExpect(jsonPath("$.bookingReference").value("BK-1001"));
	}

	@Test
	void createBooking_withInvalidPayload_returns400() throws Exception {
		String payload = """
				{
				  "numberOfGuests": 0
				}
				""";

		mockMvc.perform(post("/api/bookings")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Validation failed"))
				.andExpect(jsonPath("$.fieldErrors.customerId").exists())
				.andExpect(jsonPath("$.fieldErrors.roomId").exists())
				.andExpect(jsonPath("$.fieldErrors.checkInDate").exists())
				.andExpect(jsonPath("$.fieldErrors.checkOutDate").exists());
	}

	@Test
	void createBooking_whenRoomConflict_returns409() throws Exception {
		when(bookingService.createBooking(any(BookingRequest.class)))
				.thenThrow(new RoomNotAvailableException("Room 201 is already booked for the requested dates"));

		String payload = """
				{
				  "customerId": 1,
				  "roomId": 2,
				  "checkInDate": "2027-03-10",
				  "checkOutDate": "2027-03-13",
				  "numberOfGuests": 2
				}
				""";

		mockMvc.perform(post("/api/bookings")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.message").value("Room 201 is already booked for the requested dates"));
	}

	@Test
	void rescheduleBooking_returnsUpdatedBooking() throws Exception {
		when(bookingService.rescheduleBooking(eq(10L), any(BookingRescheduleRequest.class)))
				.thenReturn(sampleBooking(BookingStatus.CONFIRMED));

		String payload = """
				{
				  "roomId": 2,
				  "checkInDate": "2027-03-12",
				  "checkOutDate": "2027-03-15",
				  "numberOfGuests": 2
				}
				""";

		mockMvc.perform(put("/api/bookings/10/reschedule")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(10));
	}

	@Test
	void cancelBooking_returnsCancelledBooking() throws Exception {
		when(bookingService.cancelBooking(10L)).thenReturn(sampleBooking(BookingStatus.CANCELLED));

		mockMvc.perform(patch("/api/bookings/10/cancel").with(csrf()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CANCELLED"));
	}

	@Test
	void cancelBooking_whenAlreadyCancelled_returns400() throws Exception {
		when(bookingService.cancelBooking(10L))
				.thenThrow(new InvalidBookingException("Booking is already cancelled"));

		mockMvc.perform(patch("/api/bookings/10/cancel").with(csrf()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.message").value("Booking is already cancelled"));
	}
}
