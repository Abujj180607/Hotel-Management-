package com.hotel.management.dto;

import com.hotel.management.enums.UserRole;

public class AuthUserResponse {

	private Long id;
	private String username;
	private UserRole role;
	private Long customerId;

	public AuthUserResponse() {
	}

	public AuthUserResponse(Long id, String username, UserRole role) {
		this(id, username, role, null);
	}

	public AuthUserResponse(Long id, String username, UserRole role, Long customerId) {
		this.id = id;
		this.username = username;
		this.role = role;
		this.customerId = customerId;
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

	public Long getCustomerId() {
		return customerId;
	}

	public void setCustomerId(Long customerId) {
		this.customerId = customerId;
	}
}
