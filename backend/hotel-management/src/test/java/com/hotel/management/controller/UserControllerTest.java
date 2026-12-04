package com.hotel.management.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hotel.management.dto.UserRequest;
import com.hotel.management.dto.UserResponse;
import com.hotel.management.enums.UserRole;
import com.hotel.management.exception.DuplicateResourceException;
import com.hotel.management.exception.ResourceNotFoundException;
import com.hotel.management.service.UserService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserController.class)
@WithMockUser(roles = "ADMIN")
class UserControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private UserService userService;

	private UserResponse sampleUser() {
		LocalDateTime now = LocalDateTime.of(2026, 12, 1, 10, 0);
		return new UserResponse(1L, "staff_user", UserRole.STAFF, true, now, now);
	}

	@Test
	void getAllUsers_returnsList() throws Exception {
		when(userService.getAllUsers()).thenReturn(List.of(sampleUser()));

		mockMvc.perform(get("/api/users"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].username").value("staff_user"))
				.andExpect(jsonPath("$[0].passwordHash").doesNotExist());
	}

	@Test
	void updateUser_returnsUpdatedUser() throws Exception {
		LocalDateTime now = LocalDateTime.of(2026, 12, 1, 10, 0);
		UserResponse disabled = new UserResponse(1L, "staff_user", UserRole.STAFF, false, now, now);
		when(userService.getUserById(1L)).thenReturn(sampleUser());
		when(userService.updateUser(org.mockito.ArgumentMatchers.eq(1L), any(UserRequest.class))).thenReturn(disabled);

		mockMvc.perform(put("/api/users/1")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "username": "staff_user",
								  "role": "STAFF",
								  "enabled": false
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.enabled").value(false))
				.andExpect(jsonPath("$.passwordHash").doesNotExist());
	}

	@Test
	void getUserById_returnsUserWithoutPassword() throws Exception {
		when(userService.getUserById(1L)).thenReturn(sampleUser());

		mockMvc.perform(get("/api/users/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.username").value("staff_user"))
				.andExpect(jsonPath("$.role").value("STAFF"))
				.andExpect(jsonPath("$.enabled").value(true))
				.andExpect(jsonPath("$.password").doesNotExist())
				.andExpect(jsonPath("$.passwordHash").doesNotExist());
	}

	@Test
	void getUserById_whenNotFound_returns404() throws Exception {
		when(userService.getUserById(55L))
				.thenThrow(new ResourceNotFoundException("User not found with ID: 55"));

		mockMvc.perform(get("/api/users/55"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.message").value("User not found with ID: 55"));
	}

	@Test
	void createUser_withValidPayload_returns201WithoutPassword() throws Exception {
		when(userService.createUser(any(UserRequest.class))).thenReturn(sampleUser());

		String payload = """
				{
				  "username": "staff_user",
				  "password": "StrongPassword123",
				  "role": "STAFF",
				  "enabled": true
				}
				""";

		mockMvc.perform(post("/api/users")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.username").value("staff_user"))
				.andExpect(jsonPath("$.password").doesNotExist())
				.andExpect(jsonPath("$.passwordHash").doesNotExist());
	}

	@Test
	void createUser_withInvalidPayload_returns400() throws Exception {
		String payload = """
				{
				  "username": "ab",
				  "password": "123",
				  "enabled": true
				}
				""";

		mockMvc.perform(post("/api/users")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Validation failed"))
				.andExpect(jsonPath("$.fieldErrors.username").exists())
				.andExpect(jsonPath("$.fieldErrors.password").exists())
				.andExpect(jsonPath("$.fieldErrors.role").exists());
	}

	@Test
	void createUser_whenDuplicateUsername_returns409() throws Exception {
		when(userService.createUser(any(UserRequest.class)))
				.thenThrow(new DuplicateResourceException("User already exists with username: staff_user"));

		String payload = """
				{
				  "username": "staff_user",
				  "password": "StrongPassword123",
				  "role": "STAFF",
				  "enabled": true
				}
				""";

		mockMvc.perform(post("/api/users")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.message").value("User already exists with username: staff_user"));
	}
}
