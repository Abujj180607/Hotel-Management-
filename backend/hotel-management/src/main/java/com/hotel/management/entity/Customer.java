package com.hotel.management.entity;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(
		name = "customers",
		uniqueConstraints = {
				@UniqueConstraint(name = "uk_customers_email", columnNames = "email"),
				@UniqueConstraint(name = "uk_customers_id_proof", columnNames = "id_proof_number")
		}
)
@AttributeOverride(name = "id", column = @Column(name = "customer_id"))
public class Customer extends Person {

	@NotBlank(message = "ID proof number is required")
	@Size(max = 50, message = "ID proof number must not exceed 50 characters")
	@Column(name = "id_proof_number", nullable = false, length = 50)
	private String idProofNumber;

	@Size(max = 255, message = "Address must not exceed 255 characters")
	@Column(name = "address", length = 255)
	private String address;

	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id", unique = true)
	private User user;

	protected Customer() {
	}

	public Customer(
			String firstName,
			String lastName,
			String email,
			String phone,
			String idProofNumber,
			String address) {
		super(firstName, lastName, email, phone);
		this.idProofNumber = idProofNumber;
		this.address = address;
	}

	@Override
	public String getPersonRole() {
		return "CUSTOMER";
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

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}
}
