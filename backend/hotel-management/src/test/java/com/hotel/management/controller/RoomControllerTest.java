package com.hotel.management.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hotel.management.dto.RoomRequest;
import com.hotel.management.dto.RoomResponse;
import com.hotel.management.enums.RoomStatus;
import com.hotel.management.enums.RoomType;
import com.hotel.management.exception.DuplicateResourceException;
import com.hotel.management.exception.InvalidBookingException;
import com.hotel.management.exception.ResourceNotFoundException;
import com.hotel.management.exception.ValidationException;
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

@WebMvcTest(RoomController.class)
@WithMockUser(roles = "ADMIN")
class RoomControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private RoomService roomService;

	private RoomResponse sampleRoom() {
		LocalDateTime now = LocalDateTime.of(2026, 12, 1, 10, 0);
		return new RoomResponse(
				1L,
				"101",
				RoomType.DELUXE,
				new BigDecimal("199.99"),
				RoomStatus.AVAILABLE,
				1,
				2,
				"Ocean view",
				now,
				now
		);
	}

	@Test
	void getAllRooms_returnsList() throws Exception {
		when(roomService.getAllRooms()).thenReturn(List.of(sampleRoom()));

		mockMvc.perform(get("/api/rooms"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(1))
				.andExpect(jsonPath("$[0].roomNumber").value("101"))
				.andExpect(jsonPath("$[0].roomType").value("DELUXE"))
				.andExpect(jsonPath("$[0].pricePerNight").value(199.99))
				.andExpect(jsonPath("$[0].status").value("AVAILABLE"));
	}

	@Test
	void getRoomsFilteredByTypeAndStatus_returnsFilteredList() throws Exception {
		when(roomService.getRoomsByTypeAndStatus(RoomType.DELUXE, RoomStatus.AVAILABLE))
				.thenReturn(List.of(sampleRoom()));

		mockMvc.perform(get("/api/rooms")
						.param("type", "DELUXE")
						.param("status", "AVAILABLE"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].roomNumber").value("101"));
	}

	@Test
	void getRoomsFilteredWithMissingParam_returns400() throws Exception {
		when(roomService.getRoomsByTypeAndStatus(RoomType.DELUXE, null))
				.thenThrow(new ValidationException("Room type and status are required"));

		mockMvc.perform(get("/api/rooms").param("type", "DELUXE"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.message").value("Room type and status are required"));
	}

	@Test
	void getRoomById_whenNotFound_returns404() throws Exception {
		when(roomService.getRoomById(99L))
				.thenThrow(new ResourceNotFoundException("Room not found with ID: 99"));

		mockMvc.perform(get("/api/rooms/99"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.message").value("Room not found with ID: 99"))
				.andExpect(jsonPath("$.path").value("/api/rooms/99"));
	}

	@Test
	void getAvailableRooms_returnsMatchingRooms() throws Exception {
		LocalDate checkIn = LocalDate.of(2027, 2, 10);
		LocalDate checkOut = LocalDate.of(2027, 2, 14);
		when(roomService.findAvailableRooms(checkIn, checkOut, 2)).thenReturn(List.of(sampleRoom()));

		mockMvc.perform(get("/api/rooms/available")
						.param("checkInDate", "2027-02-10")
						.param("checkOutDate", "2027-02-14")
						.param("minCapacity", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(1))
				.andExpect(jsonPath("$[0].capacity").value(2));
	}

	@Test
	void createRoom_withValidPayload_returns201() throws Exception {
		when(roomService.createRoom(any(RoomRequest.class))).thenReturn(sampleRoom());

		String payload = """
				{
				  "roomNumber": "101",
				  "roomType": "DELUXE",
				  "pricePerNight": 199.99,
				  "status": "AVAILABLE",
				  "floor": 1,
				  "capacity": 2,
				  "description": "Ocean view"
				}
				""";

		mockMvc.perform(post("/api/rooms")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.roomNumber").value("101"));
	}

	@Test
	void createRoom_withInvalidPayload_returns400WithFieldErrors() throws Exception {
		String payload = """
				{
				  "roomNumber": "",
				  "pricePerNight": -5,
				  "floor": -1,
				  "capacity": 0
				}
				""";

		mockMvc.perform(post("/api/rooms")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.message").value("Validation failed"))
				.andExpect(jsonPath("$.fieldErrors.roomNumber").exists())
				.andExpect(jsonPath("$.fieldErrors.roomType").exists())
				.andExpect(jsonPath("$.fieldErrors.status").exists());
	}

	@Test
	void createRoom_whenDuplicateRoomNumber_returns409() throws Exception {
		when(roomService.createRoom(any(RoomRequest.class)))
				.thenThrow(new DuplicateResourceException("Room already exists with number: 101"));

		String payload = """
				{
				  "roomNumber": "101",
				  "roomType": "DELUXE",
				  "pricePerNight": 199.99,
				  "status": "AVAILABLE",
				  "floor": 1,
				  "capacity": 2
				}
				""";

		mockMvc.perform(post("/api/rooms")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.message").value("Room already exists with number: 101"));
	}

	@Test
	void updateRoom_returnsUpdatedRoom() throws Exception {
		RoomResponse updated = new RoomResponse(
				1L, "101", RoomType.SUITE, new BigDecimal("299.99"), RoomStatus.AVAILABLE,
				1, 4, "Upgraded", LocalDateTime.now(), LocalDateTime.now());
		when(roomService.updateRoom(eq(1L), any(RoomRequest.class))).thenReturn(updated);

		String payload = """
				{
				  "roomNumber": "101",
				  "roomType": "SUITE",
				  "pricePerNight": 299.99,
				  "status": "AVAILABLE",
				  "floor": 1,
				  "capacity": 4,
				  "description": "Upgraded"
				}
				""";

		mockMvc.perform(put("/api/rooms/1")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.roomType").value("SUITE"))
				.andExpect(jsonPath("$.pricePerNight").value(299.99));
	}

	@Test
	void deleteRoom_returns204() throws Exception {
		doNothing().when(roomService).deleteRoom(1L);

		mockMvc.perform(delete("/api/rooms/1").with(csrf()))
				.andExpect(status().isNoContent());
	}

	@Test
	void deleteRoom_withBookingHistory_returns400() throws Exception {
		doThrow(new InvalidBookingException("Cannot delete room with existing booking history"))
				.when(roomService).deleteRoom(1L);

		mockMvc.perform(delete("/api/rooms/1").with(csrf()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.message").value("Cannot delete room with existing booking history"));
	}
}
