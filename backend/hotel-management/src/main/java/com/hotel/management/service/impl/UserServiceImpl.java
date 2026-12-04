package com.hotel.management.service.impl;

import com.hotel.management.dto.UserRequest;
import com.hotel.management.dto.UserResponse;
import com.hotel.management.entity.User;
import com.hotel.management.exception.DuplicateResourceException;
import com.hotel.management.exception.ResourceNotFoundException;
import com.hotel.management.exception.ValidationException;
import com.hotel.management.repository.CustomerRepository;
import com.hotel.management.repository.EmployeeRepository;
import com.hotel.management.repository.UserRepository;
import com.hotel.management.service.UserService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserServiceImpl extends AbstractBaseService implements UserService {

	private final UserRepository userRepository;
	private final CustomerRepository customerRepository;
	private final EmployeeRepository employeeRepository;

	public UserServiceImpl(
			UserRepository userRepository,
			CustomerRepository customerRepository,
			EmployeeRepository employeeRepository) {
		this.userRepository = userRepository;
		this.customerRepository = customerRepository;
		this.employeeRepository = employeeRepository;
	}

	@Override
	@Transactional
	public UserResponse createUser(UserRequest request) {
		validateRequest(request);
		String username = requireNonBlank(request.getUsername(), "Username");
		String password = requireNonBlank(request.getPassword(), "Password");
		if (userRepository.existsByUsername(username)) {
			throw new DuplicateResourceException("User already exists with username: " + username);
		}
		try {
			User user = new User(username, password, request.getRole());
			user.setEnabled(request.isEnabled());
			return toResponse(userRepository.save(user));
		} catch (IllegalArgumentException ex) {
			throw new ValidationException(ex.getMessage());
		}
	}

	@Override
	public UserResponse getUserById(Long id) {
		requirePositiveId(id, "User ID");
		return toResponse(findUserOrThrow(id));
	}

	@Override
	public UserResponse getUserByUsername(String username) {
		String normalized = requireNonBlank(username, "Username");
		User user = userRepository.findByUsername(normalized)
				.orElseThrow(() -> new ResourceNotFoundException("User not found with username: " + normalized));
		return toResponse(user);
	}

	@Override
	public List<UserResponse> getAllUsers() {
		return userRepository.findAll().stream()
				.map(this::toResponse)
				.toList();
	}

	@Override
	@Transactional
	public UserResponse updateUser(Long id, UserRequest request) {
		requirePositiveId(id, "User ID");
		validateRequest(request);
		User user = findUserOrThrow(id);
		String newUsername = requireNonBlank(request.getUsername(), "Username");
		if (!user.getUsername().equals(newUsername) && userRepository.existsByUsername(newUsername)) {
			throw new DuplicateResourceException("User already exists with username: " + newUsername);
		}
		user.setUsername(newUsername);
		user.setRole(request.getRole());
		user.setEnabled(request.isEnabled());
		if (request.getPassword() != null && !request.getPassword().isBlank()) {
			try {
				user.setPassword(request.getPassword());
			} catch (IllegalArgumentException ex) {
				throw new ValidationException(ex.getMessage());
			}
		}
		return toResponse(userRepository.save(user));
	}

	@Override
	@Transactional
	public void deleteUser(Long id) {
		requirePositiveId(id, "User ID");
		User user = findUserOrThrow(id);
		if (customerRepository.existsByUserId(id) || employeeRepository.existsByUserId(id)) {
			throw new ValidationException("Cannot delete user linked to an existing customer or employee profile");
		}
		userRepository.delete(user);
	}

	private User findUserOrThrow(Long id) {
		return userRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));
	}

	private UserResponse toResponse(User user) {
		return new UserResponse(
				user.getId(),
				user.getUsername(),
				user.getRole(),
				user.isEnabled(),
				user.getCreatedAt(),
				user.getUpdatedAt()
		);
	}
}
