package com.hotel.management.service;

import com.hotel.management.dto.EmployeeRequest;
import com.hotel.management.dto.EmployeeResponse;
import com.hotel.management.enums.EmployeeRole;
import java.util.List;

public interface EmployeeService {

	EmployeeResponse createEmployee(EmployeeRequest request);

	EmployeeResponse getEmployeeById(Long id);

	EmployeeResponse getEmployeeByEmployeeCode(String employeeCode);

	List<EmployeeResponse> getAllEmployees();

	List<EmployeeResponse> getEmployeesByRole(EmployeeRole role);

	EmployeeResponse updateEmployee(Long id, EmployeeRequest request);

	void deleteEmployee(Long id);
}
