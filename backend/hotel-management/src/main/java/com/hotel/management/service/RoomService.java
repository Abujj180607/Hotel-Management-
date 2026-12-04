package com.hotel.management.service;

import com.hotel.management.dto.RoomRequest;
import com.hotel.management.dto.RoomResponse;
import com.hotel.management.enums.RoomStatus;
import com.hotel.management.enums.RoomType;
import java.time.LocalDate;
import java.util.List;

public interface RoomService {

	RoomResponse createRoom(RoomRequest request);

	RoomResponse getRoomById(Long id);

	RoomResponse getRoomByRoomNumber(String roomNumber);

	List<RoomResponse> getAllRooms();

	List<RoomResponse> getRoomsByTypeAndStatus(RoomType roomType, RoomStatus status);

	List<RoomResponse> findAvailableRooms(LocalDate checkInDate, LocalDate checkOutDate, Integer minCapacity);

	boolean isRoomAvailable(Long roomId, LocalDate checkInDate, LocalDate checkOutDate);

	RoomResponse updateRoom(Long id, RoomRequest request);

	void deleteRoom(Long id);
}
