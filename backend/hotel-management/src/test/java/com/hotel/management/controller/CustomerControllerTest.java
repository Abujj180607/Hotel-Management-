package com.hotel.management.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hotel.management.dto.CustomerRequest;
import com.hotel.management.dto.CustomerResponse;
import com.hotel.management.exception.DuplicateResourceException;
import com.hotel.management.exception.ResourceNotFoundException;
import com.hotel.management.service.CustomerService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CustomerController.class)
@WithMockUser(roles = "ADMIN")
class CustomerControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CustomerService customerService;

	private CustomerResponse sampleCustomer() {
		LocalDateTime now = LocalDateTime.of(2026, 12, 1, 10, 0);
		return new CustomerResponse(
				1L, "Alice", "Johnson", "Alice Johnson",
				"alice@example.com", "+1 555-222-3344", "PASS-101", "78 Pine Rd",
				null, null, now, now
		);
	}

	@Test
	void getAllCustomers_returnsList() throws Exception {
		when(customerService.getAllCustomers()).thenReturn(List.of(sampleCustomer()));

		mockMvc.perform(get("/api/customers"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(1))
				.andExpect(jsonPath("$[0].fullName").value("Alice Johnson"))
				.andExpect(jsonPath("$[0].email").value("alice@example.com"));
	}

	@Test
	void getCustomerById_whenNotFound_returns404() throws Exception {
		when(customerService.getCustomerById(42L))
				.thenThrow(new ResourceNotFoundException("Customer not found with ID: 42"));

		mockMvc.perform(get("/api/customers/42"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.message").value("Customer not found with ID: 42"));
	}

	@Test
	void createCustomer_withValidPayload_returns201() throws Exception {
		when(customerService.createCustomer(any(CustomerRequest.class))).thenReturn(sampleCustomer());

		String payload = """
				{
				  "firstName": "Alice",
				  "lastName": "Johnson",
				  "email": "alice@example.com",
				  "phone": "+1 555-222-3344",
				  "idProofNumber": "PASS-101",
				  "address": "78 Pine Rd"
				}
				""";

		mockMvc.perform(post("/api/customers")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.idProofNumber").value("PASS-101"));
	}

	@Test
	void createCustomer_withInvalidPayload_returns400() throws Exception {
		String payload = """
				{
				  "firstName": "",
				  "lastName": "Johnson",
				  "email": "not-an-email",
				  "phone": "123",
				  "idProofNumber": ""
				}
				""";

		mockMvc.perform(post("/api/customers")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Validation failed"))
				.andExpect(jsonPath("$.fieldErrors.firstName").exists())
				.andExpect(jsonPath("$.fieldErrors.email").exists())
				.andExpect(jsonPath("$.fieldErrors.phone").exists())
				.andExpect(jsonPath("$.fieldErrors.idProofNumber").exists());
	}

	@Test
	void createCustomer_whenDuplicateEmail_returns409() throws Exception {
		when(customerService.createCustomer(any(CustomerRequest.class)))
				.thenThrow(new DuplicateResourceException("Customer already exists with email: alice@example.com"));

		String payload = """
				{
				  "firstName": "Alice",
				  "lastName": "Johnson",
				  "email": "alice@example.com",
				  "phone": "+1 555-222-3344",
				  "idProofNumber": "PASS-101"
				}
				""";

		mockMvc.perform(post("/api/customers")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.message").value("Customer already exists with email: alice@example.com"));
	}

	@Test
	void updateCustomer_returnsUpdatedCustomer() throws Exception {
		CustomerResponse updated = new CustomerResponse(
				1L, "Alice", "Williams", "Alice Williams",
				"alice@example.com", "+1 555-222-9999", "PASS-101", "90 Maple Rd",
				null, null, LocalDateTime.now(), LocalDateTime.now());
		when(customerService.updateCustomer(eq(1L), any(CustomerRequest.class))).thenReturn(updated);

		String payload = """
				{
				  "firstName": "Alice",
				  "lastName": "Williams",
				  "email": "alice@example.com",
				  "phone": "+1 555-222-9999",
				  "idProofNumber": "PASS-101",
				  "address": "90 Maple Rd"
				}
				""";

		mockMvc.perform(put("/api/customers/1")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.lastName").value("Williams"));
	}

	@Test
	void deleteCustomer_returns204() throws Exception {
		doNothing().when(customerService).deleteCustomer(1L);

		mockMvc.perform(delete("/api/customers/1").with(csrf()))
				.andExpect(status().isNoContent());
	}
}
