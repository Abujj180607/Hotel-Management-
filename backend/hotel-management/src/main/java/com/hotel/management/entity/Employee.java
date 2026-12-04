package com.hotel.management.entity;

import com.hotel.management.enums.EmployeeRole;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(
		name = "employees",
		uniqueConstraints = {
				@UniqueConstraint(name = "uk_employees_email", columnNames = "email"),
				@UniqueConstraint(name = "uk_employees_code", columnNames = "employee_code")
		}
)
@AttributeOverride(name = "id", column = @Column(name = "employee_id"))
public class Employee extends Person {

	@NotBlank(message = "Employee code is required")
	@Size(max = 30, message = "Employee code must not exceed 30 characters")
	@Column(name = "employee_code", nullable = false, length = 30)
	private String employeeCode;

	@NotNull(message = "Employee role is required")
	@Enumerated(EnumType.STRING)
	@Column(name = "role", nullable = false, length = 30)
	private EmployeeRole role;

	@NotNull(message = "Salary is required")
	@DecimalMin(value = "0.00", message = "Salary cannot be negative")
	@Digits(integer = 10, fraction = 2, message = "Salary must have at most 2 decimal places")
	@Column(name = "salary", nullable = false, precision = 12, scale = 2)
	private BigDecimal salary;

	@NotNull(message = "Hire date is required")
	@Column(name = "hire_date", nullable = false)
	private LocalDate hireDate;

	@Column(name = "active", nullable = false)
	private boolean active = true;

	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id", unique = true)
	private User user;

	protected Employee() {
	}

	public Employee(
			String firstName,
			String lastName,
			String email,
			String phone,
			String employeeCode,
			EmployeeRole role,
			BigDecimal salary,
			LocalDate hireDate) {
		super(firstName, lastName, email, phone);
		this.employeeCode = employeeCode;
		this.role = role;
		this.salary = salary;
		this.hireDate = hireDate;
		this.active = true;
	}

	@Override
	public String getPersonRole() {
		return role != null ? role.name() : "EMPLOYEE";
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

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}
}
