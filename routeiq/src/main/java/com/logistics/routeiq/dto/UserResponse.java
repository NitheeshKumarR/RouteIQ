package com.logistics.routeiq.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.logistics.routeiq.model.Driver;
import com.logistics.routeiq.model.User;
import com.logistics.routeiq.model.UserRole;
import java.time.LocalDateTime;

/**
 * API response for authenticated user info and admin user views.
 * Never includes passwordHash.
 * Maps USER -> "CUSTOMER" in role string (see integration-decisions.md ID-001).
 */
public record UserResponse(
		Long id,
		String username,
		String email,
		String displayName,
		String role,
		String accountStatus,
		String phoneNumber,
		String address,
		String driverApprovalStatus,
		String driverRejectionReason,
		LocalDateTime createdAt,
		@JsonProperty("token") String token) {

	public static UserResponse from(User user) {
		return from(user, null, null);
	}

	public static UserResponse from(User user, String jwtToken) {
		return from(user, jwtToken, null);
	}

	public static UserResponse from(User user, String jwtToken, Driver driver) {
		return new UserResponse(
				user.getId(),
				user.getUsername(),
				user.getEmail(),
				user.getDisplayName(),
				user.getRole().toApiString(),
				user.getAccountStatus(),
				user.getPhoneNumber(),
				user.getAddress(),
				driver != null ? driver.getApprovalStatus() : null,
				driver != null ? driver.getRejectionReason() : null,
				user.getCreatedAt(),
				jwtToken);
	}

	public static UserResponse admin(String token) {
		return new UserResponse(
				0L, "admin", "admin@routeiq.com", "RouteIQ Admin", "ADMIN",
				"ACTIVE", null, null, null, null, null, token);
	}

	public UserResponse(Long id, String username, String email, String displayName, UserRole role) {
		this(id, username, email, displayName, role.toApiString(), "ACTIVE", null, null, null, null, null, null);
	}
}
