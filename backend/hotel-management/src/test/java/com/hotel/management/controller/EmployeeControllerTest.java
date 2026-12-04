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

import com.hotel.management.dto.EmployeeRequest;
import com.hotel.management.dto.EmployeeResponse;
import com.hotel.management.enums.EmployeeRole;
import com.hotel.management.exception.DuplicateResourceException;
import com.hotel.management.exception.ResourceNotFoundException;
import com.hotel.management.service.EmployeeService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(EmployeeController.class)
@WithMockUser(roles = "ADMIN")
class EmployeeControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private EmployeeService employeeService;

	private EmployeeResponse sampleEmployee() {
		LocalDateTime now = LocalDateTime.of(2026, 12, 1, 10, 0);
		return new EmployeeResponse(
				1L, "John", "Doe", "John Doe",
				"john.doe@hotel.com", "+1 555-111-2222", "EMP-001",
				EmployeeRole.RECEPTIONIST, new BigDecimal("45000.00"),
				LocalDate.of(2025, 1, 15), true, null, null, now, now
		);
	}

	@Test
	void getAllEmployees_returnsList() throws Exception {
		when(employeeService.getAllEmployees()).thenReturn(List.of(sampleEmployee()));

		mockMvc.perform(get("/api/employees"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(1))
				.andExpect(jsonPath("$[0].employeeCode").value("EMP-001"))
				.andExpect(jsonPath("$[0].role").value("RECEPTIONIST"));
	}

	@Test
	void getEmployeeById_whenNotFound_returns404() throws Exception {
		when(employeeService.getEmployeeById(88L))
				.thenThrow(new ResourceNotFoundException("Employee not found with ID: 88"));

		mockMvc.perform(get("/api/employees/88"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.message").value("Employee not found with ID: 88"));
	}

	@Test
	void createEmployee_withValidPayload_returns201() throws Exception {
		when(employeeService.createEmployee(any(EmployeeRequest.class))).thenReturn(sampleEmployee());

		String payload = """
				{
				  "firstName": "John",
				  "lastName": "Doe",
				  "email": "john.doe@hotel.com",
				  "phone": "+1 555-111-2222",
				  "employeeCode": "EMP-001",
				  "role": "RECEPTIONIST",
				  "salary": 45000.00,
				  "hireDate": "2025-01-15",
				  "active": true
				}
				""";

		mockMvc.perform(post("/api/employees")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.employeeCode").value("EMP-001"));
	}

	@Test
	void createEmployee_withInvalidPayload_returns400() throws Exception {
		String payload = """
				{
				  "firstName": "",
				  "email": "bad-email",
				  "salary": -100,
				  "active": true
				}
				""";

		mockMvc.perform(post("/api/employees")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Validation failed"))
				.andExpect(jsonPath("$.fieldErrors.firstName").exists())
				.andExpect(jsonPath("$.fieldErrors.email").exists())
				.andExpect(jsonPath("$.fieldErrors.employeeCode").exists())
				.andExpect(jsonPath("$.fieldErrors.role").exists());
	}

	@Test
	void createEmployee_whenDuplicateCode_returns409() throws Exception {
		when(employeeService.createEmployee(any(EmployeeRequest.class)))
				.thenThrow(new DuplicateResourceException("Employee already exists with code: EMP-001"));

		String payload = """
				{
				  "firstName": "John",
				  "lastName": "Doe",
				  "email": "john.doe@hotel.com",
				  "phone": "+1 555-111-2222",
				  "employeeCode": "EMP-001",
				  "role": "RECEPTIONIST",
				  "salary": 45000.00,
				  "hireDate": "2025-01-15",
				  "active": true
				}
				""";

		mockMvc.perform(post("/api/employees")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.message").value("Employee already exists with code: EMP-001"));
	}

	@Test
	void updateEmployee_returnsUpdatedEmployee() throws Exception {
		EmployeeResponse updated = new EmployeeResponse(
				1L, "John", "Doe", "John Doe",
				"john.doe@hotel.com", "+1 555-111-2222", "EMP-001",
				EmployeeRole.MANAGER, new BigDecimal("60000.00"),
				LocalDate.of(2025, 1, 15), true, null, null, LocalDateTime.now(), LocalDateTime.now());
		when(employeeService.updateEmployee(eq(1L), any(EmployeeRequest.class))).thenReturn(updated);

		String payload = """
				{
				  "firstName": "John",
				  "lastName": "Doe",
				  "email": "john.doe@hotel.com",
				  "phone": "+1 555-111-2222",
				  "employeeCode": "EMP-001",
				  "role": "MANAGER",
				  "salary": 60000.00,
				  "hireDate": "2025-01-15",
				  "active": true
				}
				""";

		mockMvc.perform(put("/api/employees/1")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.role").value("MANAGER"))
				.andExpect(jsonPath("$.salary").value(60000.00));
	}

	@Test
	void deleteEmployee_returns204() throws Exception {
		doNothing().when(employeeService).deleteEmployee(1L);

		mockMvc.perform(delete("/api/employees/1").with(csrf()))
				.andExpect(status().isNoContent());
	}
}
