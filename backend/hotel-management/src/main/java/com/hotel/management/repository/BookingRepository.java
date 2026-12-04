package com.hotel.management.repository;

import com.hotel.management.entity.Booking;
import com.hotel.management.enums.BookingStatus;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {

	Optional<Booking> findByBookingReference(String bookingReference);

	boolean existsByBookingReference(String bookingReference);

	List<Booking> findByCustomerIdAndStatus(Long customerId, BookingStatus status);

	List<Booking> findByCustomerId(Long customerId);

	List<Booking> findByRoomId(Long roomId);

	@Query("""
			SELECT COUNT(b) > 0 FROM Booking b
			WHERE b.room.id = :roomId
			  AND b.status IN :blockingStatuses
			  AND b.checkInDate < :checkOutDate
			  AND b.checkOutDate > :checkInDate
			""")
	boolean existsOverlappingBooking(
			@Param("roomId") Long roomId,
			@Param("checkInDate") LocalDate checkInDate,
			@Param("checkOutDate") LocalDate checkOutDate,
			@Param("blockingStatuses") Collection<BookingStatus> blockingStatuses);

	@Query("""
			SELECT COUNT(b) > 0 FROM Booking b
			WHERE b.room.id = :roomId
			  AND b.id <> :excludeBookingId
			  AND b.status IN :blockingStatuses
			  AND b.checkInDate < :checkOutDate
			  AND b.checkOutDate > :checkInDate
			""")
	boolean existsOverlappingBookingExcludingId(
			@Param("roomId") Long roomId,
			@Param("excludeBookingId") Long excludeBookingId,
			@Param("checkInDate") LocalDate checkInDate,
			@Param("checkOutDate") LocalDate checkOutDate,
			@Param("blockingStatuses") Collection<BookingStatus> blockingStatuses);
}
