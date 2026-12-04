package com.hotel.management.repository;

import com.hotel.management.entity.Room;
import com.hotel.management.enums.BookingStatus;
import com.hotel.management.enums.RoomStatus;
import com.hotel.management.enums.RoomType;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoomRepository extends JpaRepository<Room, Long> {

	Optional<Room> findByRoomNumber(String roomNumber);

	boolean existsByRoomNumber(String roomNumber);

	List<Room> findByRoomTypeAndStatus(RoomType roomType, RoomStatus status);

	List<Room> findByStatus(RoomStatus status);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT r FROM Room r WHERE r.id = :id")
	Optional<Room> findByIdForUpdate(@Param("id") Long id);

	@Query("""
			SELECT r FROM Room r
			WHERE r.status <> com.hotel.management.enums.RoomStatus.MAINTENANCE
			  AND (:minCapacity IS NULL OR r.capacity >= :minCapacity)
			  AND NOT EXISTS (
			      SELECT b.id FROM Booking b
			      WHERE b.room.id = r.id
			        AND b.status IN :blockingStatuses
			        AND b.checkInDate < :checkOutDate
			        AND b.checkOutDate > :checkInDate
			  )
			""")
	List<Room> findAvailableRooms(
			@Param("checkInDate") LocalDate checkInDate,
			@Param("checkOutDate") LocalDate checkOutDate,
			@Param("minCapacity") Integer minCapacity,
			@Param("blockingStatuses") Collection<BookingStatus> blockingStatuses);
}
