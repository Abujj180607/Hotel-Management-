package com.hotel.management.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hotel.management.entity.Booking;
import com.hotel.management.entity.Customer;
import com.hotel.management.entity.Payment;
import com.hotel.management.entity.Room;
import com.hotel.management.entity.User;
import com.hotel.management.enums.BookingStatus;
import com.hotel.management.enums.PaymentMethod;
import com.hotel.management.enums.PaymentStatus;
import com.hotel.management.enums.RoomStatus;
import com.hotel.management.enums.RoomType;
import com.hotel.management.enums.UserRole;
import com.hotel.management.repository.BookingRepository;
import com.hotel.management.repository.CustomerRepository;
import com.hotel.management.repository.PaymentRepository;
import com.hotel.management.repository.RoomRepository;
import com.hotel.management.repository.UserRepository;
import com.hotel.management.security.HotelPasswordEncoder;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private HotelPasswordEncoder passwordEncoder;

	@Autowired
	private CustomerRepository customerRepository;

	@Autowired
	private RoomRepository roomRepository;

	@Autowired
	private BookingRepository bookingRepository;

	@Autowired
	private PaymentRepository paymentRepository;

	@Test
	void publicRoomEndpoints_areAccessibleWithoutAuthentication() throws Exception {
		mockMvc.perform(get("/api/rooms"))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/rooms/available")
						.param("checkInDate", "2027-05-01")
						.param("checkOutDate", "2027-05-03"))
				.andExpect(status().isOk());
	}

	@Test
	void privateEndpoints_rejectUnauthenticatedRequestsWith401() throws Exception {
		mockMvc.perform(get("/api/bookings"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401));

		mockMvc.perform(get("/api/customers"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/auth/me"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void csrfProtection_rejectsStateChangingRequestWithoutToken() throws Exception {
		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"someone","password":"Password123"}
								"""))
				.andExpect(status().isForbidden());
	}

	@Test
	void loginLogoutAndSessionLifecycle_worksWithExistingPbkdf2Hash() throws Exception {
		User staff = new User("sec_staff", "StrongPass123", UserRole.STAFF);
		assertTrue(staff.getPasswordHash().startsWith("pbkdf2_sha256$"));
		assertTrue(passwordEncoder.matches("StrongPass123", staff.getPasswordHash()));
		userRepository.saveAndFlush(staff);

		MockHttpSession initialSession = new MockHttpSession();
		String initialSessionId = initialSession.getId();

		MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
						.session(initialSession)
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"sec_staff","password":"StrongPass123"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("sec_staff"))
				.andExpect(jsonPath("$.role").value("STAFF"))
				.andExpect(jsonPath("$.password").doesNotExist())
				.andExpect(jsonPath("$.passwordHash").doesNotExist())
				.andReturn();

		HttpSession postLoginSession = loginResult.getRequest().getSession(false);
		assertNotNull(postLoginSession);
		assertNotEquals(initialSessionId, postLoginSession.getId());

		mockMvc.perform(get("/api/auth/me").session((MockHttpSession) postLoginSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("sec_staff"))
				.andExpect(jsonPath("$.role").value("STAFF"));

		// STAFF can access authenticated endpoints
		mockMvc.perform(get("/api/bookings").session((MockHttpSession) postLoginSession))
				.andExpect(status().isOk());

		// STAFF cannot access ADMIN-only user management
		mockMvc.perform(post("/api/users")
						.session((MockHttpSession) postLoginSession)
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"new_u","password":"Password123","role":"CUSTOMER","enabled":true}
								"""))
				.andExpect(status().isForbidden());

		// Logout invalidates session
		mockMvc.perform(post("/api/auth/logout")
						.session((MockHttpSession) postLoginSession)
						.with(csrf()))
				.andExpect(status().isOk());

		assertTrue(((MockHttpSession) postLoginSession).isInvalid());

		mockMvc.perform(get("/api/auth/me"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void login_withWrongPasswordUnknownUserOrDisabledUser_returns401() throws Exception {
		User activeUser = new User("sec_active", "StrongPass123", UserRole.CUSTOMER);
		User disabledUser = new User("sec_disabled", "StrongPass123", UserRole.CUSTOMER);
		disabledUser.setEnabled(false);
		userRepository.saveAndFlush(activeUser);
		userRepository.saveAndFlush(disabledUser);

		// Wrong password
		mockMvc.perform(post("/api/auth/login")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"sec_active","password":"WrongPassword"}
								"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Invalid username or password"));

		// Unknown username
		mockMvc.perform(post("/api/auth/login")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"does_not_exist","password":"StrongPass123"}
								"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Invalid username or password"));

		// Disabled user
		mockMvc.perform(post("/api/auth/login")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"sec_disabled","password":"StrongPass123"}
								"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Invalid username or password"));
	}

	@Test
	void adminUser_canAccessUserManagementEndpoints() throws Exception {
		User admin = new User("sec_admin", "AdminPass123", UserRole.ADMIN);
		userRepository.saveAndFlush(admin);

		MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"sec_admin","password":"AdminPass123"}
								"""))
				.andExpect(status().isOk())
				.andReturn();

		MockHttpSession adminSession = (MockHttpSession) loginResult.getRequest().getSession(false);
		assertNotNull(adminSession);

		mockMvc.perform(get("/api/users/" + admin.getId()).session(adminSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("sec_admin"));

		mockMvc.perform(post("/api/users")
						.session(adminSession)
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"created_by_admin","password":"Password123","role":"STAFF","enabled":true}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.username").value("created_by_admin"));
	}

	@Test
	void login_locksOutAfterRepeatedFailures() throws Exception {
		User user = new User("sec_locktest", "StrongPass123", UserRole.STAFF);
		userRepository.saveAndFlush(user);

		for (int i = 0; i < 5; i++) {
			mockMvc.perform(post("/api/auth/login")
							.with(csrf())
							.contentType(MediaType.APPLICATION_JSON)
							.content("""
									{"username":"sec_locktest","password":"WrongPassword"}
									"""))
					.andExpect(status().isUnauthorized());
		}

		MvcResult lockedResult = mockMvc.perform(post("/api/auth/login")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"sec_locktest","password":"StrongPass123"}
								"""))
				.andExpect(status().isTooManyRequests())
				.andReturn();

		assertEquals(429, lockedResult.getResponse().getStatus());
	}

	@Test
	void staffUser_canOperateHotelButRejectedFromAdminEndpoints() throws Exception {
		User staff = new User("rbac_staff", "StaffPass123", UserRole.STAFF);
		userRepository.saveAndFlush(staff);

		MockHttpSession staffSession = (MockHttpSession) mockMvc.perform(post("/api/auth/login")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"rbac_staff","password":"StaffPass123"}
								"""))
				.andExpect(status().isOk())
				.andReturn().getRequest().getSession(false);

		// STAFF can view customers and bookings
		mockMvc.perform(get("/api/customers").session(staffSession)).andExpect(status().isOk());
		mockMvc.perform(get("/api/bookings").session(staffSession)).andExpect(status().isOk());

		// STAFF cannot access employees, users, or issue refunds
		mockMvc.perform(get("/api/employees").session(staffSession)).andExpect(status().isForbidden());
		mockMvc.perform(get("/api/users/1").session(staffSession)).andExpect(status().isForbidden());
		mockMvc.perform(post("/api/payments/1/refund")
						.session(staffSession)
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"transactionReference":"REF-99","amount":10.00}
								"""))
				.andExpect(status().isForbidden());
	}

	@Test
	void customerUser_canOnlyAccessOwnBookingsAndPayments() throws Exception {
		User custUser1 = userRepository.saveAndFlush(new User("rbac_cust1", "CustPass123", UserRole.CUSTOMER));
		User custUser2 = userRepository.saveAndFlush(new User("rbac_cust2", "CustPass123", UserRole.CUSTOMER));

		Customer cust1 = new Customer("Alice", "One", "alice1.rbac@example.com", "+1 555-100-0001", "ID-RBAC-1", "Addr 1");
		cust1.setUser(custUser1);
		cust1 = customerRepository.saveAndFlush(cust1);

		Customer cust2 = new Customer("Bob", "Two", "bob2.rbac@example.com", "+1 555-100-0002", "ID-RBAC-2", "Addr 2");
		cust2.setUser(custUser2);
		cust2 = customerRepository.saveAndFlush(cust2);

		Room room = roomRepository.saveAndFlush(new Room(
				"RBAC-101", RoomType.DELUXE, new BigDecimal("200.00"), RoomStatus.AVAILABLE, 1, 2, "Test"));

		Booking b1 = bookingRepository.saveAndFlush(new Booking(
				"BK-RBAC-1", cust1, room, LocalDate.of(2027, 6, 1), LocalDate.of(2027, 6, 3), 1, BookingStatus.CONFIRMED));
		Booking b2 = bookingRepository.saveAndFlush(new Booking(
				"BK-RBAC-2", cust2, room, LocalDate.of(2027, 6, 5), LocalDate.of(2027, 6, 7), 1, BookingStatus.CONFIRMED));

		Payment p1 = paymentRepository.saveAndFlush(new Payment(
				"TXN-RBAC-1", b1, new BigDecimal("400.00"), LocalDateTime.now(), PaymentMethod.CREDIT_CARD, PaymentStatus.COMPLETED, null));
		Payment p2 = paymentRepository.saveAndFlush(new Payment(
				"TXN-RBAC-2", b2, new BigDecimal("400.00"), LocalDateTime.now(), PaymentMethod.CREDIT_CARD, PaymentStatus.COMPLETED, null));

		MockHttpSession cust1Session = (MockHttpSession) mockMvc.perform(post("/api/auth/login")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"rbac_cust1","password":"CustPass123"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.customerId").value(cust1.getId()))
				.andReturn().getRequest().getSession(false);

		// Own booking & payment allowed
		mockMvc.perform(get("/api/bookings/" + b1.getId()).session(cust1Session)).andExpect(status().isOk());
		mockMvc.perform(get("/api/bookings/customer/" + cust1.getId()).session(cust1Session)).andExpect(status().isOk());
		mockMvc.perform(get("/api/payments/booking/" + b1.getId()).session(cust1Session)).andExpect(status().isOk());
		mockMvc.perform(get("/api/payments/" + p1.getId()).session(cust1Session)).andExpect(status().isOk());

		// Another customer's booking & payment rejected with 403
		mockMvc.perform(get("/api/bookings/" + b2.getId()).session(cust1Session)).andExpect(status().isForbidden());
		mockMvc.perform(get("/api/bookings/customer/" + cust2.getId()).session(cust1Session)).andExpect(status().isForbidden());
		mockMvc.perform(put("/api/bookings/" + b2.getId() + "/reschedule")
						.session(cust1Session)
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"checkInDate":"2027-06-10","checkOutDate":"2027-06-12"}
								"""))
				.andExpect(status().isForbidden());
		mockMvc.perform(patch("/api/bookings/" + b2.getId() + "/cancel")
						.session(cust1Session)
						.with(csrf()))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/payments/booking/" + b2.getId()).session(cust1Session)).andExpect(status().isForbidden());
		mockMvc.perform(get("/api/payments/" + p2.getId()).session(cust1Session)).andExpect(status().isForbidden());

		// Own booking creation allowed
		mockMvc.perform(post("/api/bookings")
						.session(cust1Session)
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(String.format("""
								{"customerId":%d,"roomId":%d,"checkInDate":"2027-08-01","checkOutDate":"2027-08-03","numberOfGuests":1}
								""", cust1.getId(), room.getId())))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.customerId").value(cust1.getId()))
				.andExpect(jsonPath("$.roomId").value(room.getId()));

		// Cannot create booking for another customer
		mockMvc.perform(post("/api/bookings")
						.session(cust1Session)
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(String.format("""
								{"customerId":%d,"roomId":%d,"checkInDate":"2027-07-01","checkOutDate":"2027-07-03","numberOfGuests":1}
								""", cust2.getId(), room.getId())))
				.andExpect(status().isForbidden());

		// Cannot access management endpoints
		mockMvc.perform(get("/api/customers").session(cust1Session)).andExpect(status().isForbidden());
		mockMvc.perform(get("/api/employees").session(cust1Session)).andExpect(status().isForbidden());
		mockMvc.perform(get("/api/bookings").session(cust1Session)).andExpect(status().isForbidden());
	}

	@Test
	void publicRegistration_createsCustomerUserAndProfileSafely() throws Exception {
		// CSRF required
		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"firstName":"New","lastName":"Guest","username":"reg_guest1","email":"reg1@example.com","phone":"+1 555-200-0001","password":"StrongPass123"}
								"""))
				.andExpect(status().isForbidden());

		// Client-supplied role is ignored; always CUSTOMER
		mockMvc.perform(post("/api/auth/register")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"firstName":"New","lastName":"Guest","username":"reg_guest1","email":"reg1@example.com","phone":"+1 555-200-0001","password":"StrongPass123","role":"ADMIN"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.username").value("reg_guest1"))
				.andExpect(jsonPath("$.role").value("CUSTOMER"))
				.andExpect(jsonPath("$.customerId").isNumber())
				.andExpect(jsonPath("$.password").doesNotExist())
				.andExpect(jsonPath("$.passwordHash").doesNotExist());

		// Duplicate username rejected
		mockMvc.perform(post("/api/auth/register")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"firstName":"Other","lastName":"Guest","username":"reg_guest1","email":"other@example.com","phone":"+1 555-200-0002","password":"StrongPass123"}
								"""))
				.andExpect(status().isConflict());

		// Duplicate email rejected
		mockMvc.perform(post("/api/auth/register")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"firstName":"Other","lastName":"Guest","username":"reg_guest2","email":"reg1@example.com","phone":"+1 555-200-0003","password":"StrongPass123"}
								"""))
				.andExpect(status().isConflict());

		// Newly registered customer can log in
		mockMvc.perform(post("/api/auth/login")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"reg_guest1","password":"StrongPass123"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.role").value("CUSTOMER"))
				.andExpect(jsonPath("$.customerId").isNumber());
	}
}
