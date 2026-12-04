package com.hotel.management.service.impl;

import com.hotel.management.dto.EmployeeRequest;
import com.hotel.management.dto.EmployeeResponse;
import com.hotel.management.entity.Employee;
import com.hotel.management.entity.User;
import com.hotel.management.enums.EmployeeRole;
import com.hotel.management.exception.DuplicateResourceException;
import com.hotel.management.exception.ResourceNotFoundException;
import com.hotel.management.exception.ValidationException;
import com.hotel.management.repository.CustomerRepository;
import com.hotel.management.repository.EmployeeRepository;
import com.hotel.management.repository.UserRepository;
import com.hotel.management.service.EmployeeService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EmployeeServiceImpl extends AbstractBaseService implements EmployeeService {

	private final EmployeeRepository employeeRepository;
	private final CustomerRepository customerRepository;
	private final UserRepository userRepository;

	public EmployeeServiceImpl(
			EmployeeRepository employeeRepository,
			CustomerRepository customerRepository,
			UserRepository userRepository) {
		this.employeeRepository = employeeRepository;
		this.customerRepository = customerRepository;
		this.userRepository = userRepository;
	}

	@Override
	@Transactional
	public EmployeeResponse createEmployee(EmployeeRequest request) {
		validateRequest(request);
		String email = requireNonBlank(request.getEmail(), "Email");
		String employeeCode = requireNonBlank(request.getEmployeeCode(), "Employee code");
		if (employeeRepository.existsByEmail(email)) {
			throw new DuplicateResourceException("Employee already exists with email: " + email);
		}
		if (employeeRepository.existsByEmployeeCode(employeeCode)) {
			throw new DuplicateResourceException("Employee already exists with code: " + employeeCode);
		}
		Employee employee = new Employee(
				requireNonBlank(request.getFirstName(), "First name"),
				requireNonBlank(request.getLastName(), "Last name"),
				email,
				requireNonBlank(request.getPhone(), "Phone number"),
				employeeCode,
				request.getRole(),
				request.getSalary(),
				request.getHireDate()
		);
		employee.setActive(request.isActive());
		if (request.getUserId() != null) {
			employee.setUser(resolveUnlinkedUser(request.getUserId(), null));
		}
		return toResponse(employeeRepository.save(employee));
	}

	@Override
	public EmployeeResponse getEmployeeById(Long id) {
		requirePositiveId(id, "Employee ID");
		return toResponse(findEmployeeOrThrow(id));
	}

	@Override
	public EmployeeResponse getEmployeeByEmployeeCode(String employeeCode) {
		String normalized = requireNonBlank(employeeCode, "Employee code");
		Employee employee = employeeRepository.findByEmployeeCode(normalized)
				.orElseThrow(() -> new ResourceNotFoundException("Employee not found with code: " + normalized));
		return toResponse(employee);
	}

	@Override
	public List<EmployeeResponse> getAllEmployees() {
		return employeeRepository.findAll().stream()
				.map(this::toResponse)
				.toList();
	}

	@Override
	public List<EmployeeResponse> getEmployeesByRole(EmployeeRole role) {
		if (role == null) {
			throw new ValidationException("Employee role is required");
		}
		return employeeRepository.findByRole(role).stream()
				.map(this::toResponse)
				.toList();
	}

	@Override
	@Transactional
	public EmployeeResponse updateEmployee(Long id, EmployeeRequest request) {
		requirePositiveId(id, "Employee ID");
		validateRequest(request);
		Employee employee = findEmployeeOrThrow(id);
		String newEmail = requireNonBlank(request.getEmail(), "Email");
		String newCode = requireNonBlank(request.getEmployeeCode(), "Employee code");

		if (!employee.getEmail().equalsIgnoreCase(newEmail) && employeeRepository.existsByEmail(newEmail)) {
			throw new DuplicateResourceException("Employee already exists with email: " + newEmail);
		}
		if (!employee.getEmployeeCode().equals(newCode) && employeeRepository.existsByEmployeeCode(newCode)) {
			throw new DuplicateResourceException("Employee already exists with code: " + newCode);
		}

		employee.setFirstName(requireNonBlank(request.getFirstName(), "First name"));
		employee.setLastName(requireNonBlank(request.getLastName(), "Last name"));
		employee.setEmail(newEmail);
		employee.setPhone(requireNonBlank(request.getPhone(), "Phone number"));
		employee.setEmployeeCode(newCode);
		employee.setRole(request.getRole());
		employee.setSalary(request.getSalary());
		employee.setHireDate(request.getHireDate());
		employee.setActive(request.isActive());

		if (request.getUserId() != null) {
			Long currentUserId = employee.getUser() != null ? employee.getUser().getId() : null;
			employee.setUser(resolveUnlinkedUser(request.getUserId(), currentUserId));
		} else {
			employee.setUser(null);
		}
		return toResponse(employeeRepository.save(employee));
	}

	@Override
	@Transactional
	public void deleteEmployee(Long id) {
		requirePositiveId(id, "Employee ID");
		Employee employee = findEmployeeOrThrow(id);
		employeeRepository.delete(employee);
	}

	private User resolveUnlinkedUser(Long userId, Long currentUserId) {
		requirePositiveId(userId, "User ID");
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
		boolean sameUser = currentUserId != null && currentUserId.equals(userId);
		if (!sameUser && (employeeRepository.existsByUserId(userId) || customerRepository.existsByUserId(userId))) {
			throw new DuplicateResourceException("User ID " + userId + " is already linked to another profile");
		}
		return user;
	}

	private Employee findEmployeeOrThrow(Long id) {
		return employeeRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Employee not found with ID: " + id));
	}

	private EmployeeResponse toResponse(Employee employee) {
		User user = employee.getUser();
		return new EmployeeResponse(
				employee.getId(),
				employee.getFirstName(),
				employee.getLastName(),
				employee.getFullName(),
				employee.getEmail(),
				employee.getPhone(),
				employee.getEmployeeCode(),
				employee.getRole(),
				employee.getSalary(),
				employee.getHireDate(),
				employee.isActive(),
				user != null ? user.getId() : null,
				user != null ? user.getUsername() : null,
				employee.getCreatedAt(),
				employee.getUpdatedAt()
		);
	}
}
