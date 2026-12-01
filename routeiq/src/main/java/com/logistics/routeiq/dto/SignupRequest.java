package com.logistics.routeiq.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.logistics.routeiq.model.UserRole;

/**
 * Request DTO for user registration.
 * licenseNumber, phoneNumber, address used for driver registration.
 */
public record SignupRequest(
		@NotBlank @Size(min = 3, max = 50) String username,
		@NotBlank @Email @Size(max = 254) String email,
		@NotBlank @Size(min = 8, max = 128) String password,
		@Size(max = 100) String displayName,
		UserRole role,
		// Optional driver-specific fields
		String licenseNumber,
		String phoneNumber,
		String address,
		String emergencyContact,
		String licenseExpiryDate) {

	/** Backward-compat constructor without driver fields. */
	public SignupRequest(String username, String email, String password, String displayName, UserRole role) {
		this(username, email, password, displayName, role, null, null, null, null, null);
	}
}
