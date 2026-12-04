package com.hotel.management.repository;

import com.hotel.management.entity.User;
import com.hotel.management.enums.UserRole;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByUsername(String username);

	boolean existsByUsername(String username);

	boolean existsByRole(UserRole role);
}
