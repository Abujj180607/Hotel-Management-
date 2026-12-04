package com.hotel.management.dto;

import com.hotel.management.enums.EmployeeRole;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public class EmployeeRequest {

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

	@NotBlank(message = "Employee code is required")
	@Size(max = 30, message = "Employee code must not exceed 30 characters")
	private String employeeCode;

	@NotNull(message = "Employee role is required")
	private EmployeeRole role;

	@NotNull(message = "Salary is required")
	@DecimalMin(value = "0.00", message = "Salary cannot be negative")
	@Digits(integer = 10, fraction = 2, message = "Salary must have at most 2 decimal places")
	private BigDecimal salary;

	@NotNull(message = "Hire date is required")
	private LocalDate hireDate;

	private boolean active = true;
	private Long userId;

	public EmployeeRequest() {
	}

	public EmployeeRequest(
			String firstName,
			String lastName,
			String email,
			String phone,
			String employeeCode,
			EmployeeRole role,
			BigDecimal salary,
			LocalDate hireDate,
			boolean active,
			Long userId) {
		this.firstName = firstName;
		this.lastName = lastName;
		this.email = email;
		this.phone = phone;
		this.employeeCode = employeeCode;
		this.role = role;
		this.salary = salary;
		this.hireDate = hireDate;
		this.active = active;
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

	public String getEmployeeCode() {
		return employeeCode;
	}

	public void setEmployeeCode(String employeeCode) {
		this.employeeCode = employeeCode;
	}

	public EmployeeRole getRole() {
		return role;
	}

	public void setRole(EmployeeRole role) {
		this.role = role;
	}

	public BigDecimal getSalary() {
		return salary;
	}

	public void setSalary(BigDecimal salary) {
		this.salary = salary;
	}

	public LocalDate getHireDate() {
		return hireDate;
	}

	public void setHireDate(LocalDate hireDate) {
		this.hireDate = hireDate;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}
}
