package com.logistics.routeiq.dto;

import com.logistics.routeiq.model.User;
import com.logistics.routeiq.model.UserRole;

public record UserResponse(Long id, String username, String email, String displayName, UserRole role) {

	public static UserResponse from(User user) {
		return new UserResponse(
				user.getId(),
				user.getUsername(),
				user.getEmail(),
				user.getDisplayName(),
				user.getRole());
	}
}
