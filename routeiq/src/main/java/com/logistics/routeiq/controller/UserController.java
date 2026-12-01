package com.logistics.routeiq.controller;

import com.logistics.routeiq.dto.Member1Dtos.*;
import com.logistics.routeiq.dto.UserResponse;
import com.logistics.routeiq.service.UserService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

	private final UserService userService;

	public UserController(UserService userService) {
		this.userService = userService;
	}

	@GetMapping("/me")
	public UserResponse currentUser(Authentication authentication) {
		return userService.getCurrentUser(authentication.getName());
	}

	@PutMapping("/me")
	public UserResponse updateProfile(
			Authentication authentication,
			@Valid @RequestBody UpdateProfileRequest request) {
		return userService.updateOwnProfile(authentication.getName(), request);
	}

	@PatchMapping("/me/password")
	public ResponseEntity<Map<String, String>> changePassword(
			Authentication authentication,
			@Valid @RequestBody ChangePasswordRequest request) {
		userService.changeOwnPassword(authentication.getName(), request);
		return ResponseEntity.ok(Map.of("message", "Password updated successfully"));
	}

	@GetMapping
	@PreAuthorize("hasRole('ADMIN')")
	public Page<UserResponse> listUsers(
			@RequestParam(required = false) String role,
			@RequestParam(required = false) String status,
			@RequestParam(required = false) String search,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(defaultValue = "createdAt") String sortBy,
			@RequestParam(defaultValue = "desc") String sortDir) {
		Sort sort = "asc".equalsIgnoreCase(sortDir)
				? Sort.by(sortBy).ascending()
				: Sort.by(sortBy).descending();
		return userService.listUsers(role, status, search, PageRequest.of(page, Math.min(size, 100), sort));
	}

	@GetMapping("/statistics")
	@PreAuthorize("hasRole('ADMIN')")
	public UserStatisticsResponse statistics() {
		return userService.getStatistics();
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public UserResponse getUser(@PathVariable Long id) {
		return userService.getUserById(id);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public UserResponse updateUser(
			@PathVariable Long id,
			@Valid @RequestBody AdminUpdateUserRequest request,
			Authentication authentication) {
		return userService.adminUpdateUser(id, request, authentication.getName());
	}

	@PatchMapping("/{id}/status")
	@PreAuthorize("hasRole('ADMIN')")
	public UserResponse updateStatus(
			@PathVariable Long id,
			@Valid @RequestBody UserStatusRequest request,
			Authentication authentication) {
		return userService.updateAccountStatus(id, request, authentication.getName());
	}
}
