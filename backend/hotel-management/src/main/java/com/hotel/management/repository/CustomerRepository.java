package com.hotel.management.repository;

import com.hotel.management.entity.Customer;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

	Optional<Customer> findByEmail(String email);

	Optional<Customer> findByPhone(String phone);

	Optional<Customer> findByEmailAndPhone(String email, String phone);

	boolean existsByEmail(String email);

	boolean existsByIdProofNumber(String idProofNumber);

	boolean existsByUserId(Long userId);

	Optional<Customer> findByUserUsername(String username);
}
