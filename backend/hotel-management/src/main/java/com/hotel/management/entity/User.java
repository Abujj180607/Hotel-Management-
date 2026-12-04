package com.hotel.management.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.hotel.management.enums.UserRole;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity
@Table(
		name = "users",
		uniqueConstraints = @UniqueConstraint(name = "uk_users_username", columnNames = "username")
)
@AttributeOverride(name = "id", column = @Column(name = "user_id"))
public class User extends BaseEntity {

	@NotBlank(message = "Username is required")
	@Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
	@Column(name = "username", nullable = false, length = 50)
	private String username;

	@JsonIgnore
	@NotBlank(message = "Password hash is required")
	@Column(name = "password_hash", nullable = false, length = 255)
	private String passwordHash;

	@NotNull(message = "User role is required")
	@Enumerated(EnumType.STRING)
	@Column(name = "role", nullable = false, length = 20)
	private UserRole role;

	@Column(name = "enabled", nullable = false)
	private boolean enabled = true;

	protected User() {
	}

	public User(String username, String rawPassword, UserRole role) {
		this.username = username;
		setPassword(rawPassword);
		this.role = role;
		this.enabled = true;
	}

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	@JsonIgnore
	public String getPasswordHash() {
		return passwordHash;
	}

	public void setPassword(String rawPassword) {
		this.passwordHash = PasswordHasher.hash(rawPassword);
	}

	public void assignEncodedPassword(String encodedPassword) {
		if (!PasswordHasher.isSupportedHashFormat(encodedPassword)) {
			throw new IllegalArgumentException("Encoded password must use a recognized hash format");
		}
		this.passwordHash = encodedPassword;
	}

	public boolean verifyPassword(String rawPassword) {
		return PasswordHasher.verify(rawPassword, this.passwordHash);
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
}
