package com.hotel.management.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hotel.management.dto.RoomRequest;
import com.hotel.management.dto.RoomResponse;
import com.hotel.management.entity.Booking;
import com.hotel.management.entity.Room;
import com.hotel.management.enums.RoomStatus;
import com.hotel.management.enums.RoomType;
import com.hotel.management.exception.DuplicateResourceException;
import com.hotel.management.exception.InvalidBookingException;
import com.hotel.management.repository.BookingRepository;
import com.hotel.management.repository.RoomRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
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
class RoomServiceImplTest {

	@Mock
	private RoomRepository roomRepository;

	@Mock
	private BookingRepository bookingRepository;

	@InjectMocks
	private RoomServiceImpl roomService;

	@Test
	void createRoom_savesAndReturnsDto() {
		RoomRequest request = new RoomRequest(
				"101", RoomType.DELUXE, new BigDecimal("199.99"), RoomStatus.AVAILABLE, 1, 2, "Ocean view");
		when(roomRepository.existsByRoomNumber("101")).thenReturn(false);
		when(roomRepository.save(any(Room.class))).thenAnswer(invocation -> {
			Room saved = invocation.getArgument(0);
			ReflectionTestUtils.setField(saved, "id", 1L);
			return saved;
		});

		RoomResponse response = roomService.createRoom(request);

		assertEquals(1L, response.getId());
		assertEquals("101", response.getRoomNumber());
		assertEquals(new BigDecimal("199.99"), response.getPricePerNight());
	}

	@Test
	void createRoom_duplicateRoomNumber_throwsDuplicateResourceException() {
		RoomRequest request = new RoomRequest(
				"101", RoomType.SINGLE, new BigDecimal("99.00"), RoomStatus.AVAILABLE, 1, 1, null);
		when(roomRepository.existsByRoomNumber("101")).thenReturn(true);

		assertThrows(DuplicateResourceException.class, () -> roomService.createRoom(request));
	}

	@Test
	void isRoomAvailable_returnsFalseWhenUnderMaintenance() {
		Room room = new Room(
				"202", RoomType.SUITE, new BigDecimal("350.00"), RoomStatus.MAINTENANCE, 2, 4, "Renovation");
		ReflectionTestUtils.setField(room, "id", 2L);
		when(roomRepository.findById(2L)).thenReturn(Optional.of(room));

		boolean available = roomService.isRoomAvailable(
				2L, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 12));

		assertFalse(available);
	}

	@Test
	void isRoomAvailable_returnsTrueWhenNoBlockingOverlapExists() {
		Room room = new Room(
				"203", RoomType.DOUBLE, new BigDecimal("150.00"), RoomStatus.AVAILABLE, 2, 2, null);
		ReflectionTestUtils.setField(room, "id", 3L);
		when(roomRepository.findById(3L)).thenReturn(Optional.of(room));
		when(bookingRepository.existsOverlappingBooking(any(), any(), any(), any())).thenReturn(false);

		boolean available = roomService.isRoomAvailable(
				3L, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 12));

		assertTrue(available);
	}

	@Test
	void deleteRoom_withExistingBookings_throwsInvalidBookingException() {
		Room room = new Room(
				"204", RoomType.SINGLE, new BigDecimal("100.00"), RoomStatus.AVAILABLE, 2, 1, null);
		ReflectionTestUtils.setField(room, "id", 4L);
		when(roomRepository.findById(4L)).thenReturn(Optional.of(room));
		when(bookingRepository.findByRoomId(4L)).thenReturn(List.of(org.mockito.Mockito.mock(Booking.class)));

		assertThrows(InvalidBookingException.class, () -> roomService.deleteRoom(4L));
	}

	@Test
	void deleteRoom_withoutBookings_deletesRoom() {
		Room room = new Room(
				"205", RoomType.SINGLE, new BigDecimal("100.00"), RoomStatus.AVAILABLE, 2, 1, null);
		ReflectionTestUtils.setField(room, "id", 5L);
		when(roomRepository.findById(5L)).thenReturn(Optional.of(room));
		when(bookingRepository.findByRoomId(5L)).thenReturn(Collections.emptyList());

		roomService.deleteRoom(5L);

		verify(roomRepository).delete(room);
	}
}
