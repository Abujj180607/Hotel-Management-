package com.hotel.management.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CustomerRequest {

	@NotBlank(message = "First name is required")
	@Size(max = 50, message = "First name must not exceed 50 characters")
	private String firstName;

	@NotBlank(message = "Last name is required")
	@Size(max = 50, message = "Last name must not exceed 50 characters")
	private String lastName;

	@NotBlank(message = "Email is required")
	@Email(message = "Email must be valid")
	@Size(max = 100, message = "Email must not exceed 100 characters")
	private String email;

	@NotBlank(message = "Phone number is required")
	@Pattern(
			regexp = "^(?=(?:.*\\d){7,20})\\+?[0-9\\-()\\s]{7,20}$",
			message = "Phone number must contain 7 to 20 digits and valid formatting characters"
	)
	@Size(max = 20, message = "Phone number must not exceed 20 characters")
	private String phone;

	@NotBlank(message = "ID proof number is required")
	@Size(max = 50, message = "ID proof number must not exceed 50 characters")
	private String idProofNumber;

	@Size(max = 255, message = "Address must not exceed 255 characters")
	private String address;

	private Long userId;

	public CustomerRequest() {
	}

	public CustomerRequest(
			String firstName,
			String lastName,
			String email,
			String phone,
			String idProofNumber,
			String address,
			Long userId) {
		this.firstName = firstName;
		this.lastName = lastName;
		this.email = email;
		this.phone = phone;
		this.idProofNumber = idProofNumber;
		this.address = address;
		this.userId = userId;
	}

	public String getFirstName() {
		return firstName;
	}

	public void setFirstName(String firstName) {
		this.firstName = firstName;
	}

	public String getLastName() {
		return lastName;
	}

	public void setLastName(String lastName) {
		this.lastName = lastName;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	public String getIdProofNumber() {
		return idProofNumber;
	}

	public void setIdProofNumber(String idProofNumber) {
		this.idProofNumber = idProofNumber;
	}

	public String getAddress() {
		return address;
	}

	public void setAddress(String address) {
		this.address = address;
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}
}
