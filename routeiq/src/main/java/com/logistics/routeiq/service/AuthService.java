package com.logistics.routeiq.service;

import com.logistics.routeiq.config.AdminAccount;
import com.logistics.routeiq.dto.SignupRequest;
import com.logistics.routeiq.dto.UserResponse;
import com.logistics.routeiq.model.Driver;
import com.logistics.routeiq.model.PasswordResetToken;
import com.logistics.routeiq.model.Role;
import com.logistics.routeiq.model.User;
import com.logistics.routeiq.model.UserRole;
import com.logistics.routeiq.repository.DriverRepository;
import com.logistics.routeiq.repository.PasswordResetTokenRepository;
import com.logistics.routeiq.repository.RoleRepository;
import com.logistics.routeiq.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final DriverRepository driverRepository;
	private final PasswordResetTokenRepository passwordResetTokenRepository;
	private final PasswordEncoder passwordEncoder;
	private final AccountAuditService auditService;

	public AuthService(
			UserRepository userRepository,
			RoleRepository roleRepository,
			DriverRepository driverRepository,
			PasswordResetTokenRepository passwordResetTokenRepository,
			PasswordEncoder passwordEncoder,
			AccountAuditService auditService) {
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.driverRepository = driverRepository;
		this.passwordResetTokenRepository = passwordResetTokenRepository;
		this.passwordEncoder = passwordEncoder;
		this.auditService = auditService;
	}

	@Transactional
	public UserResponse register(SignupRequest request) {
		if (request.role() == UserRole.ADMIN) {
			throw new IllegalArgumentException("Admin accounts are provisioned by RouteIQ");
		}
		UserRole requestedRole = request.role() == null ? UserRole.USER : request.role();
		if (requestedRole == UserRole.DRIVER) {
			return registerDriver(request, request);
		}
		validatePasswordStrength(request.password());
		User savedUser = createBaseUser(request, UserRole.USER, "ACTIVE");
		auditService.log(savedUser.getId(), savedUser.getUsername(), "CUSTOMER_REGISTERED", "USER", savedUser.getId(),
				"Customer account registered");
		return UserResponse.from(savedUser);
	}

	@Transactional
	public UserResponse registerDriver(SignupRequest baseRequest, SignupRequest details) {
		if (baseRequest.role() == UserRole.ADMIN) {
			throw new IllegalArgumentException("Admin accounts are provisioned by RouteIQ");
		}
		validatePasswordStrength(baseRequest.password());

		String licenseNumber = blankToNull(details.licenseNumber());
		String phone = blankToNull(details.phoneNumber());
		String address = blankToNull(details.address());
		String emergencyContact = blankToNull(details.emergencyContact());

		if (licenseNumber == null) {
			throw new IllegalArgumentException("Driving licence number is required for driver registration");
		}

		LocalDate expiryDate = null;
		if (details.licenseExpiryDate() != null && !details.licenseExpiryDate().isBlank()) {
			try {
				expiryDate = LocalDate.parse(details.licenseExpiryDate().trim());
			} catch (Exception e) {
				throw new IllegalArgumentException("Invalid licence expiry date format (expected YYYY-MM-DD)");
			}
			if (!expiryDate.isAfter(LocalDate.now())) {
				throw new IllegalArgumentException("Driving licence expiry date must be in the future");
			}
		}

		User savedUser = createBaseUser(baseRequest, UserRole.DRIVER, "PENDING_APPROVAL");
		if (phone != null) savedUser.setPhoneNumber(phone);
		if (address != null) savedUser.setAddress(address);
		savedUser = userRepository.save(savedUser);

		Driver driver = new Driver(savedUser);
		driver.setLicenseNumber(licenseNumber);
		driver.setLicenseExpiryDate(expiryDate);
		driver.setLicenseVerificationStatus("PENDING");
		driver.setPhoneNumber(phone);
		driver.setAddress(address);
		driver.setEmergencyContact(emergencyContact);
		driver.setApprovalStatus("PENDING");
		driver.setStatus("UNAVAILABLE");
		Driver savedDriver = driverRepository.save(driver);

		auditService.log(savedUser.getId(), savedUser.getUsername(), "DRIVER_REGISTERED", "DRIVER", savedDriver.getId(),
				"Driver application submitted with licence " + licenseNumber);

		return UserResponse.from(savedUser, null, savedDriver);
	}

	private User createBaseUser(SignupRequest request, UserRole roleEnum, String accountStatus) {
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
		user.setPhoneNumber(blankToNull(request.phoneNumber()));
		user.setAddress(blankToNull(request.address()));
		user.setAccountStatus(accountStatus);
		user.setEnabled(true);

		Role role = roleRepository.findByName(roleEnum)
				.orElseGet(() -> roleRepository.save(new Role(roleEnum)));
		user.setRole(role);

		try {
			return userRepository.save(user);
		} catch (DataIntegrityViolationException exception) {
			throw new IllegalArgumentException("Username or email is already in use", exception);
		}
	}

	public void validatePasswordStrength(String password) {
		if (password == null || password.length() < 8) {
			throw new IllegalArgumentException("Password must be at least 8 characters long");
		}
		boolean hasUpper = password.chars().anyMatch(Character::isUpperCase);
		boolean hasLower = password.chars().anyMatch(Character::isLowerCase);
		boolean hasDigit = password.chars().anyMatch(Character::isDigit);
		if (!hasUpper || !hasLower || !hasDigit) {
			throw new IllegalArgumentException("Password must include uppercase, lowercase, and numeric characters");
		}
	}

	@Transactional
	public String createPasswordResetToken(String email) {
		if (email == null || email.isBlank()) {
			throw new IllegalArgumentException("Email is required");
		}
		User user = userRepository.findByEmailIgnoreCase(email.trim()).orElse(null);
		if (user == null || user.getRole() == UserRole.ADMIN) {
			// Return null without revealing account existence
			return null;
		}
		String rawToken = UUID.randomUUID().toString();
		String hash = sha256(rawToken);
		passwordResetTokenRepository.save(new PasswordResetToken(user, hash, LocalDateTime.now().plusMinutes(30)));
		auditService.log(user.getId(), user.getUsername(), "PASSWORD_RESET_REQUESTED", "USER", user.getId(),
				"Password reset token issued");
		return rawToken;
	}

	@Transactional
	public void resetPassword(String rawToken, String newPassword) {
		if (rawToken == null || rawToken.isBlank()) {
			throw new IllegalArgumentException("Reset token is required");
		}
		validatePasswordStrength(newPassword);
		PasswordResetToken prt = passwordResetTokenRepository.findByTokenHash(sha256(rawToken.trim()))
				.orElseThrow(() -> new IllegalArgumentException("Invalid or expired reset token"));
		if (prt.isUsed() || prt.getExpiresAt().isBefore(LocalDateTime.now())) {
			throw new IllegalArgumentException("Reset token is expired or already used");
		}
		User user = prt.getUser();
		user.setPasswordHash(passwordEncoder.encode(newPassword));
		userRepository.save(user);
		prt.setUsed(true);
		passwordResetTokenRepository.save(prt);
		auditService.log(user.getId(), user.getUsername(), "PASSWORD_RESET_COMPLETED", "USER", user.getId(),
				"Password reset completed");
	}

	private String sha256(String value) {
		try {
			MessageDigest md = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(md.digest(value.getBytes(StandardCharsets.UTF_8)));
		} catch (Exception e) {
			throw new IllegalStateException("Hashing unavailable", e);
		}
	}

	private String blankToNull(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}
}
