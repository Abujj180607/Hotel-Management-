package com.hotel.management.controller;

import com.hotel.management.dto.RoomRequest;
import com.hotel.management.dto.RoomResponse;
import com.hotel.management.enums.RoomStatus;
import com.hotel.management.enums.RoomType;
import com.hotel.management.service.RoomService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

	private final RoomService roomService;

	public RoomController(RoomService roomService) {
		this.roomService = roomService;
	}

	@GetMapping
	public ResponseEntity<List<RoomResponse>> getRooms(
			@RequestParam(required = false) RoomType type,
			@RequestParam(required = false) RoomStatus status) {
		if (type != null || status != null) {
			return ResponseEntity.ok(roomService.getRoomsByTypeAndStatus(type, status));
		}
		return ResponseEntity.ok(roomService.getAllRooms());
	}

	@GetMapping("/{id}")
	public ResponseEntity<RoomResponse> getRoomById(@PathVariable Long id) {
		return ResponseEntity.ok(roomService.getRoomById(id));
	}

	@GetMapping("/available")
	public ResponseEntity<List<RoomResponse>> getAvailableRooms(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkInDate,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOutDate,
			@RequestParam(required = false) Integer minCapacity) {
		return ResponseEntity.ok(roomService.findAvailableRooms(checkInDate, checkOutDate, minCapacity));
	}

	@PostMapping
	public ResponseEntity<RoomResponse> createRoom(@Valid @RequestBody RoomRequest request) {
		RoomResponse created = roomService.createRoom(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(created);
	}

	@PutMapping("/{id}")
	public ResponseEntity<RoomResponse> updateRoom(
			@PathVariable Long id,
			@Valid @RequestBody RoomRequest request) {
		return ResponseEntity.ok(roomService.updateRoom(id, request));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> deleteRoom(@PathVariable Long id) {
		roomService.deleteRoom(id);
		return ResponseEntity.noContent().build();
	}
}
