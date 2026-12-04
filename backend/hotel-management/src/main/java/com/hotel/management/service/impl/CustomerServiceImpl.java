package com.hotel.management.service.impl;

import com.hotel.management.dto.CustomerRequest;
import com.hotel.management.dto.CustomerResponse;
import com.hotel.management.entity.Customer;
import com.hotel.management.entity.User;
import com.hotel.management.exception.DuplicateResourceException;
import com.hotel.management.exception.InvalidBookingException;
import com.hotel.management.exception.ResourceNotFoundException;
import com.hotel.management.repository.BookingRepository;
import com.hotel.management.repository.CustomerRepository;
import com.hotel.management.repository.EmployeeRepository;
import com.hotel.management.repository.UserRepository;
import com.hotel.management.service.CustomerService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CustomerServiceImpl extends AbstractBaseService implements CustomerService {

	private final CustomerRepository customerRepository;
	private final UserRepository userRepository;
	private final EmployeeRepository employeeRepository;
	private final BookingRepository bookingRepository;

	public CustomerServiceImpl(
			CustomerRepository customerRepository,
			UserRepository userRepository,
			EmployeeRepository employeeRepository,
			BookingRepository bookingRepository) {
		this.customerRepository = customerRepository;
		this.userRepository = userRepository;
		this.employeeRepository = employeeRepository;
		this.bookingRepository = bookingRepository;
	}

	@Override
	@Transactional
	public CustomerResponse createCustomer(CustomerRequest request) {
		validateRequest(request);
		String email = requireNonBlank(request.getEmail(), "Email");
		String idProofNumber = requireNonBlank(request.getIdProofNumber(), "ID proof number");
		if (customerRepository.existsByEmail(email)) {
			throw new DuplicateResourceException("Customer already exists with email: " + email);
		}
		if (customerRepository.existsByIdProofNumber(idProofNumber)) {
			throw new DuplicateResourceException("Customer already exists with ID proof number: " + idProofNumber);
		}
		Customer customer = new Customer(
				requireNonBlank(request.getFirstName(), "First name"),
				requireNonBlank(request.getLastName(), "Last name"),
				email,
				requireNonBlank(request.getPhone(), "Phone number"),
				idProofNumber,
				normalizeOptional(request.getAddress())
		);
		if (request.getUserId() != null) {
			customer.setUser(resolveUnlinkedUser(request.getUserId(), null));
		}
		return toResponse(customerRepository.save(customer));
	}

	@Override
	public CustomerResponse getCustomerById(Long id) {
		requirePositiveId(id, "Customer ID");
		return toResponse(findCustomerOrThrow(id));
	}

	@Override
	public CustomerResponse getCustomerByEmailAndPhone(String email, String phone) {
		String normalizedEmail = requireNonBlank(email, "Email");
		String normalizedPhone = requireNonBlank(phone, "Phone number");
		Customer customer = customerRepository.findByEmailAndPhone(normalizedEmail, normalizedPhone)
				.orElseThrow(() -> new ResourceNotFoundException(
						"Customer not found with email: " + normalizedEmail + " and phone: " + normalizedPhone));
		return toResponse(customer);
	}

	@Override
	public List<CustomerResponse> getAllCustomers() {
		return customerRepository.findAll().stream()
				.map(this::toResponse)
				.toList();
	}

	@Override
	@Transactional
	public CustomerResponse updateCustomer(Long id, CustomerRequest request) {
		requirePositiveId(id, "Customer ID");
		validateRequest(request);
		Customer customer = findCustomerOrThrow(id);
		String newEmail = requireNonBlank(request.getEmail(), "Email");
		String newIdProof = requireNonBlank(request.getIdProofNumber(), "ID proof number");

		if (!customer.getEmail().equalsIgnoreCase(newEmail) && customerRepository.existsByEmail(newEmail)) {
			throw new DuplicateResourceException("Customer already exists with email: " + newEmail);
		}
		if (!customer.getIdProofNumber().equals(newIdProof) && customerRepository.existsByIdProofNumber(newIdProof)) {
			throw new DuplicateResourceException("Customer already exists with ID proof number: " + newIdProof);
		}

		customer.setFirstName(requireNonBlank(request.getFirstName(), "First name"));
		customer.setLastName(requireNonBlank(request.getLastName(), "Last name"));
		customer.setEmail(newEmail);
		customer.setPhone(requireNonBlank(request.getPhone(), "Phone number"));
		customer.setIdProofNumber(newIdProof);
		customer.setAddress(normalizeOptional(request.getAddress()));

		if (request.getUserId() != null) {
			Long currentUserId = customer.getUser() != null ? customer.getUser().getId() : null;
			customer.setUser(resolveUnlinkedUser(request.getUserId(), currentUserId));
		} else {
			customer.setUser(null);
		}
		return toResponse(customerRepository.save(customer));
	}

	@Override
	@Transactional
	public void deleteCustomer(Long id) {
		requirePositiveId(id, "Customer ID");
		Customer customer = findCustomerOrThrow(id);
		if (!bookingRepository.findByCustomerId(id).isEmpty()) {
			throw new InvalidBookingException("Cannot delete customer with existing booking history");
		}
		customerRepository.delete(customer);
	}

	private User resolveUnlinkedUser(Long userId, Long currentUserId) {
		requirePositiveId(userId, "User ID");
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
		boolean sameUser = currentUserId != null && currentUserId.equals(userId);
		if (!sameUser && (customerRepository.existsByUserId(userId) || employeeRepository.existsByUserId(userId))) {
			throw new DuplicateResourceException("User ID " + userId + " is already linked to another profile");
		}
		return user;
	}

	private Customer findCustomerOrThrow(Long id) {
		return customerRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Customer not found with ID: " + id));
	}

	private CustomerResponse toResponse(Customer customer) {
		User user = customer.getUser();
		return new CustomerResponse(
				customer.getId(),
				customer.getFirstName(),
				customer.getLastName(),
				customer.getFullName(),
				customer.getEmail(),
				customer.getPhone(),
				customer.getIdProofNumber(),
				customer.getAddress(),
				user != null ? user.getId() : null,
				user != null ? user.getUsername() : null,
				customer.getCreatedAt(),
				customer.getUpdatedAt()
		);
	}
}
