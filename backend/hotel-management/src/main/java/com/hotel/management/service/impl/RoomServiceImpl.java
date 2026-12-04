package com.hotel.management.service.impl;

import com.hotel.management.dto.RoomRequest;
import com.hotel.management.dto.RoomResponse;
import com.hotel.management.entity.Room;
import com.hotel.management.enums.RoomStatus;
import com.hotel.management.enums.RoomType;
import com.hotel.management.exception.DuplicateResourceException;
import com.hotel.management.exception.InvalidBookingException;
import com.hotel.management.exception.ResourceNotFoundException;
import com.hotel.management.exception.ValidationException;
import com.hotel.management.repository.BookingRepository;
import com.hotel.management.repository.RoomRepository;
import com.hotel.management.service.RoomService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RoomServiceImpl extends AbstractBaseService implements RoomService {

	private final RoomRepository roomRepository;
	private final BookingRepository bookingRepository;

	public RoomServiceImpl(RoomRepository roomRepository, BookingRepository bookingRepository) {
		this.roomRepository = roomRepository;
		this.bookingRepository = bookingRepository;
	}

	@Override
	@Transactional
	public RoomResponse createRoom(RoomRequest request) {
		validateRequest(request);
		String roomNumber = requireNonBlank(request.getRoomNumber(), "Room number");
		if (roomRepository.existsByRoomNumber(roomNumber)) {
			throw new DuplicateResourceException("Room already exists with number: " + roomNumber);
		}
		Room room = new Room(
				roomNumber,
				request.getRoomType(),
				request.getPricePerNight(),
				request.getStatus(),
				request.getFloor(),
				request.getCapacity(),
				normalizeOptional(request.getDescription())
		);
		return toResponse(roomRepository.save(room));
	}

	@Override
	public RoomResponse getRoomById(Long id) {
		requirePositiveId(id, "Room ID");
		return toResponse(findRoomOrThrow(id));
	}

	@Override
	public RoomResponse getRoomByRoomNumber(String roomNumber) {
		String normalized = requireNonBlank(roomNumber, "Room number");
		Room room = roomRepository.findByRoomNumber(normalized)
				.orElseThrow(() -> new ResourceNotFoundException("Room not found with number: " + normalized));
		return toResponse(room);
	}

	@Override
	public List<RoomResponse> getAllRooms() {
		return roomRepository.findAll().stream()
				.map(this::toResponse)
				.toList();
	}

	@Override
	public List<RoomResponse> getRoomsByTypeAndStatus(RoomType roomType, RoomStatus status) {
		if (roomType == null || status == null) {
			throw new ValidationException("Room type and status are required");
		}
		return roomRepository.findByRoomTypeAndStatus(roomType, status).stream()
				.map(this::toResponse)
				.toList();
	}

	@Override
	public List<RoomResponse> findAvailableRooms(LocalDate checkInDate, LocalDate checkOutDate, Integer minCapacity) {
		validateDateRange(checkInDate, checkOutDate);
		if (minCapacity != null && minCapacity < 1) {
			throw new ValidationException("Minimum capacity must be at least 1");
		}
		return roomRepository.findAvailableRooms(checkInDate, checkOutDate, minCapacity, BLOCKING_BOOKING_STATUSES)
				.stream()
				.map(this::toResponse)
				.toList();
	}

	@Override
	public boolean isRoomAvailable(Long roomId, LocalDate checkInDate, LocalDate checkOutDate) {
		requirePositiveId(roomId, "Room ID");
		validateDateRange(checkInDate, checkOutDate);
		Room room = findRoomOrThrow(roomId);
		if (room.getStatus() == RoomStatus.MAINTENANCE) {
			return false;
		}
		return !bookingRepository.existsOverlappingBooking(
				roomId,
				checkInDate,
				checkOutDate,
				BLOCKING_BOOKING_STATUSES
		);
	}

	@Override
	@Transactional
	public RoomResponse updateRoom(Long id, RoomRequest request) {
		requirePositiveId(id, "Room ID");
		validateRequest(request);
		Room room = findRoomOrThrow(id);
		String newRoomNumber = requireNonBlank(request.getRoomNumber(), "Room number");
		if (!room.getRoomNumber().equals(newRoomNumber) && roomRepository.existsByRoomNumber(newRoomNumber)) {
			throw new DuplicateResourceException("Room already exists with number: " + newRoomNumber);
		}
		room.setRoomNumber(newRoomNumber);
		room.setRoomType(request.getRoomType());
		room.setPricePerNight(request.getPricePerNight());
		room.setStatus(request.getStatus());
		room.setFloor(request.getFloor());
		room.setCapacity(request.getCapacity());
		room.setDescription(normalizeOptional(request.getDescription()));
		return toResponse(roomRepository.save(room));
	}

	@Override
	@Transactional
	public void deleteRoom(Long id) {
		requirePositiveId(id, "Room ID");
		Room room = findRoomOrThrow(id);
		if (!bookingRepository.findByRoomId(id).isEmpty()) {
			throw new InvalidBookingException("Cannot delete room with existing booking history");
		}
		roomRepository.delete(room);
	}

	private Room findRoomOrThrow(Long id) {
		return roomRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Room not found with ID: " + id));
	}

	private RoomResponse toResponse(Room room) {
		return new RoomResponse(
				room.getId(),
				room.getRoomNumber(),
				room.getRoomType(),
				room.getPricePerNight(),
				room.getStatus(),
				room.getFloor(),
				room.getCapacity(),
				room.getDescription(),
				room.getCreatedAt(),
				room.getUpdatedAt()
		);
	}
}
