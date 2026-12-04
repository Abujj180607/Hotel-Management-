package com.hotel.management.dto;

import com.hotel.management.enums.UserRole;
import java.time.LocalDateTime;

public class UserResponse {

	private Long id;
	private String username;
	private UserRole role;
	private boolean enabled;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	public UserResponse() {
	}

	public UserResponse(
			Long id,
			String username,
			UserRole role,
			boolean enabled,
			LocalDateTime createdAt,
			LocalDateTime updatedAt) {
		this.id = id;
		this.username = username;
		this.role = role;
		this.enabled = enabled;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public UserRole getRole() {
		return role;
	}

	public void setRole(UserRole role) {
		this.role = role;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}
}
