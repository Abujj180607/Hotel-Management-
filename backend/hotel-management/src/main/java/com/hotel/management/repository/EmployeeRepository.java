package com.hotel.management.repository;

import com.hotel.management.entity.Employee;
import com.hotel.management.enums.EmployeeRole;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

	Optional<Employee> findByEmployeeCode(String employeeCode);

	boolean existsByEmployeeCode(String employeeCode);

	boolean existsByEmail(String email);

	boolean existsByUserId(Long userId);

	List<Employee> findByRole(EmployeeRole role);
}
