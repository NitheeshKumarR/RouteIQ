package com.logistics.routeiq.service;

import com.logistics.routeiq.dto.SignupRequest;
import com.logistics.routeiq.dto.UserResponse;
import com.logistics.routeiq.config.AdminAccount;
import com.logistics.routeiq.model.User;
import com.logistics.routeiq.model.UserRole;
import com.logistics.routeiq.repository.UserRepository;
import com.logistics.routeiq.repository.RoleRepository;
import com.logistics.routeiq.repository.DriverRepository;
import com.logistics.routeiq.model.Role;
import com.logistics.routeiq.model.Driver;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final DriverRepository driverRepository;
	private final PasswordEncoder passwordEncoder;

	public AuthService(
			UserRepository userRepository,
			RoleRepository roleRepository,
			DriverRepository driverRepository,
			PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.driverRepository = driverRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional
	public UserResponse register(SignupRequest request) {
		if (request.role() == UserRole.ADMIN) {
			throw new IllegalArgumentException("Admin accounts are provisioned by RouteIQ");
		}
		String username = request.username().trim();
		String email = request.email().trim().toLowerCase();

		if (AdminAccount.USERNAME.equalsIgnoreCase(username) || AdminAccount.EMAIL.equalsIgnoreCase(email)) {
			throw new IllegalArgumentException("That account is reserved");
		}
		if (userRepository.existsByUsernameIgnoreCase(username)) {
			throw new IllegalArgumentException("Username is already in use");
		}
		if (userRepository.existsByEmailIgnoreCase(email)) {
			throw new IllegalArgumentException("Email is already in use");
		}

		User user = new User(
				username,
				email,
				passwordEncoder.encode(request.password()),
				blankToNull(request.displayName()));
		UserRole requestedRole = request.role() == null ? UserRole.USER : request.role();
		Role role = roleRepository.findByName(requestedRole)
				.orElseGet(() -> roleRepository.save(new Role(requestedRole)));
		user.setRole(role);
		try {
			User savedUser = userRepository.save(user);
			if (requestedRole == UserRole.DRIVER) {
				Driver driver = new Driver(savedUser);
				driverRepository.save(driver);
			}
			return UserResponse.from(savedUser);
		} catch (DataIntegrityViolationException exception) {
			throw new IllegalArgumentException("Username or email is already in use", exception);
		}
	}

	private String blankToNull(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}
}
