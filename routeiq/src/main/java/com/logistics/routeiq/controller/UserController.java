package com.logistics.routeiq.controller;

import com.logistics.routeiq.dto.UserResponse;
import com.logistics.routeiq.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

	private final UserRepository userRepository;

	public UserController(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@GetMapping("/me")
	public UserResponse currentUser(Authentication authentication) {
		return userRepository.findByUsernameIgnoreCase(authentication.getName())
				.map(UserResponse::from)
				.orElseThrow(() -> new IllegalStateException("Authenticated user no longer exists"));
	}
}
