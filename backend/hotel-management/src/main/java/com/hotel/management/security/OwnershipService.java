package com.hotel.management.security;

import com.hotel.management.entity.Booking;
import com.hotel.management.entity.Customer;
import com.hotel.management.entity.Payment;
import com.hotel.management.repository.BookingRepository;
import com.hotel.management.repository.CustomerRepository;
import com.hotel.management.repository.PaymentRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OwnershipService {

	private final CustomerRepository customerRepository;
	private final BookingRepository bookingRepository;
	private final PaymentRepository paymentRepository;

	public OwnershipService(
			CustomerRepository customerRepository,
			BookingRepository bookingRepository,
			PaymentRepository paymentRepository) {
		this.customerRepository = customerRepository;
		this.bookingRepository = bookingRepository;
		this.paymentRepository = paymentRepository;
	}

	public boolean isStaffOrAdmin() {
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth == null) {
			return false;
		}
		return auth.getAuthorities().stream()
				.anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()) || "ROLE_STAFF".equals(a.getAuthority()));
	}

	@Transactional(readOnly = true)
	public void assertCanAccessCustomer(Long customerId) {
		if (isStaffOrAdmin()) {
			return;
		}
		Customer currentCustomer = requireCurrentCustomer();
		if (!currentCustomer.getId().equals(customerId)) {
			throw new AccessDeniedException("Access denied");
		}
	}

	@Transactional(readOnly = true)
	public void assertCanAccessBooking(Long bookingId) {
		if (isStaffOrAdmin()) {
			return;
		}
		Customer currentCustomer = requireCurrentCustomer();
		Booking booking = bookingRepository.findById(bookingId).orElse(null);
		if (booking != null && !booking.getCustomer().getId().equals(currentCustomer.getId())) {
			throw new AccessDeniedException("Access denied");
		}
	}

	@Transactional(readOnly = true)
	public void assertCanAccessPayment(Long paymentId) {
		if (isStaffOrAdmin()) {
			return;
		}
		Customer currentCustomer = requireCurrentCustomer();
		Payment payment = paymentRepository.findById(paymentId).orElse(null);
		if (payment != null && !payment.getBooking().getCustomer().getId().equals(currentCustomer.getId())) {
			throw new AccessDeniedException("Access denied");
		}
	}

	@Transactional(readOnly = true)
	public Long resolveCurrentCustomerIdOrNull() {
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth == null || !auth.isAuthenticated()) {
			return null;
		}
		return customerRepository.findByUserUsername(auth.getName())
				.map(Customer::getId)
				.orElse(null);
	}

	private Customer requireCurrentCustomer() {
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth == null || !auth.isAuthenticated()) {
			throw new AccessDeniedException("Access denied");
		}
		return customerRepository.findByUserUsername(auth.getName())
				.orElseThrow(() -> new AccessDeniedException("Access denied"));
	}
}
