package com.hotel.management.repository;

import com.hotel.management.entity.Payment;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

	List<Payment> findByBookingId(Long bookingId);

	Optional<Payment> findByTransactionReference(String transactionReference);

	boolean existsByTransactionReference(String transactionReference);

	List<Payment> findByOriginalPaymentId(Long originalPaymentId);
}
