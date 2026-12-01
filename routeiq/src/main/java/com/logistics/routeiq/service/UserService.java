package com.logistics.routeiq.service;

import com.logistics.routeiq.config.AdminAccount;
import com.logistics.routeiq.dto.Member1Dtos.*;
import com.logistics.routeiq.dto.UserResponse;
import com.logistics.routeiq.model.Driver;
import com.logistics.routeiq.model.User;
import com.logistics.routeiq.model.UserRole;
import com.logistics.routeiq.repository.DriverRepository;
import com.logistics.routeiq.repository.UserRepository;
import java.util.NoSuchElementException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

	private final UserRepository userRepository;
	private final DriverRepository driverRepository;
	private final PasswordEncoder passwordEncoder;
	private final AuthService authService;
	private final AccountAuditService auditService;

	public UserService(
			UserRepository userRepository,
			DriverRepository driverRepository,
			PasswordEncoder passwordEncoder,
			AuthService authService,
			AccountAuditService auditService) {
		this.userRepository = userRepository;
		this.driverRepository = driverRepository;
		this.passwordEncoder = passwordEncoder;
		this.authService = authService;
		this.auditService = auditService;
	}

	@Transactional(readOnly = true)
	public UserResponse getCurrentUser(String username) {
		if (AdminAccount.USERNAME.equalsIgnoreCase(username)) {
			return UserResponse.admin(null);
		}
		User user = userRepository.findByUsernameIgnoreCase(username)
				.orElseThrow(() -> new NoSuchElementException("Authenticated user not found"));
		Driver driver = user.getRole() == UserRole.DRIVER
				? driverRepository.findByUserId(user.getId()).orElse(null)
				: null;
		return UserResponse.from(user, null, driver);
	}

	@Transactional
	public UserResponse updateOwnProfile(String username, UpdateProfileRequest request) {
		if (AdminAccount.USERNAME.equalsIgnoreCase(username)) {
			throw new IllegalArgumentException("Built-in admin profile is managed by environment configuration");
		}
		User user = userRepository.findByUsernameIgnoreCase(username)
				.orElseThrow(() -> new NoSuchElementException("User not found"));

		if (request.displayName() != null) {
			user.setDisplayName(request.displayName().trim().isEmpty() ? null : request.displayName().trim());
		}
		if (request.phoneNumber() != null) {
			user.setPhoneNumber(request.phoneNumber().trim().isEmpty() ? null : request.phoneNumber().trim());
		}
		if (request.address() != null) {
			user.setAddress(request.address().trim().isEmpty() ? null : request.address().trim());
		}
		User saved = userRepository.save(user);
		auditService.log(saved.getId(), saved.getUsername(), "PROFILE_UPDATED", "USER", saved.getId(),
				"User updated own profile details");
		Driver driver = saved.getRole() == UserRole.DRIVER
				? driverRepository.findByUserId(saved.getId()).orElse(null)
				: null;
		return UserResponse.from(saved, null, driver);
	}

	@Transactional
	public void changeOwnPassword(String username, ChangePasswordRequest request) {
		if (AdminAccount.USERNAME.equalsIgnoreCase(username)) {
			throw new IllegalArgumentException("Built-in admin password must be changed via ROUTEIQ_ADMIN_PASSWORD");
		}
		User user = userRepository.findByUsernameIgnoreCase(username)
				.orElseThrow(() -> new NoSuchElementException("User not found"));
		if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
			throw new IllegalArgumentException("Current password is incorrect");
		}
		authService.validatePasswordStrength(request.newPassword());
		if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
			throw new IllegalArgumentException("New password must differ from current password");
		}
		user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
		userRepository.save(user);
		auditService.log(user.getId(), user.getUsername(), "PASSWORD_CHANGED", "USER", user.getId(),
				"User changed account password");
	}

	@Transactional(readOnly = true)
	public Page<UserResponse> listUsers(String roleStr, String status, String search, Pageable pageable) {
		UserRole role = (roleStr != null && !roleStr.isBlank() && !"ALL".equalsIgnoreCase(roleStr))
				? UserRole.fromApiString(roleStr.trim())
				: null;
		String statusFilter = (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status))
				? status.trim().toUpperCase()
				: "";
		String searchFilter = (search != null && !search.isBlank())
				? "%" + search.trim().toLowerCase() + "%"
				: "";

		return userRepository.searchUsers(role, statusFilter, searchFilter, pageable)
				.map(u -> {
					Driver d = u.getRole() == UserRole.DRIVER
							? driverRepository.findByUserId(u.getId()).orElse(null)
							: null;
					return UserResponse.from(u, null, d);
				});
	}

	@Transactional(readOnly = true)
	public UserResponse getUserById(Long id) {
		User user = userRepository.findById(id)
				.orElseThrow(() -> new NoSuchElementException("User not found: " + id));
		Driver d = user.getRole() == UserRole.DRIVER
				? driverRepository.findByUserId(user.getId()).orElse(null)
				: null;
		return UserResponse.from(user, null, d);
	}

	@Transactional
	public UserResponse adminUpdateUser(Long id, AdminUpdateUserRequest request, String actorUsername) {
		User user = userRepository.findById(id)
				.orElseThrow(() -> new NoSuchElementException("User not found: " + id));
		if (request.displayName() != null) {
			user.setDisplayName(request.displayName().trim().isEmpty() ? null : request.displayName().trim());
		}
		if (request.phoneNumber() != null) {
			user.setPhoneNumber(request.phoneNumber().trim().isEmpty() ? null : request.phoneNumber().trim());
		}
		if (request.address() != null) {
			user.setAddress(request.address().trim().isEmpty() ? null : request.address().trim());
		}
		User saved = userRepository.save(user);
		auditService.log(null, actorUsername, "ADMIN_USER_UPDATED", "USER", saved.getId(),
				"Admin updated permitted user fields");
		Driver d = saved.getRole() == UserRole.DRIVER
				? driverRepository.findByUserId(saved.getId()).orElse(null)
				: null;
		return UserResponse.from(saved, null, d);
	}

	@Transactional
	public UserResponse updateAccountStatus(Long id, UserStatusRequest request, String actorUsername) {
		User user = userRepository.findById(id)
				.orElseThrow(() -> new NoSuchElementException("User not found: " + id));
		if (user.getUsername().equalsIgnoreCase(actorUsername)) {
			throw new IllegalArgumentException("You cannot suspend or modify your own account status");
		}
		if (user.getRole() == UserRole.ADMIN) {
			throw new IllegalArgumentException("Administrator accounts cannot be suspended via this endpoint");
		}
		String next = request.status().trim().toUpperCase();
		if (!next.equals("ACTIVE") && !next.equals("SUSPENDED")) {
			throw new IllegalArgumentException("Allowed account status transitions: ACTIVE or SUSPENDED");
		}
		if ("ACTIVE".equals(next)) {
			user.setEnabled(true);
			user.setAccountStatus("ACTIVE");
			if (user.getRole() == UserRole.DRIVER) {
				driverRepository.findByUserId(user.getId()).ifPresent(d -> {
					if ("SUSPENDED".equalsIgnoreCase(d.getApprovalStatus())) {
						d.setApprovalStatus("APPROVED");
						driverRepository.save(d);
					}
				});
			}
		} else {
			user.setEnabled(false);
			user.setAccountStatus("SUSPENDED");
			if (user.getRole() == UserRole.DRIVER) {
				driverRepository.findByUserId(user.getId()).ifPresent(d -> {
					d.setApprovalStatus("SUSPENDED");
					d.setStatus("UNAVAILABLE");
					driverRepository.save(d);
				});
			}
		}
		User saved = userRepository.save(user);
		auditService.log(null, actorUsername, "USER_STATUS_" + next, "USER", saved.getId(),
				request.reason() != null ? request.reason() : ("Account status set to " + next));
		Driver d = saved.getRole() == UserRole.DRIVER
				? driverRepository.findByUserId(saved.getId()).orElse(null)
				: null;
		return UserResponse.from(saved, null, d);
	}

	public UserStatisticsResponse getStatistics() {
		long total = userRepository.count();
		long customers = userRepository.countByRoleName(UserRole.USER);
		long drivers = userRepository.countByRoleName(UserRole.DRIVER);
		long active = userRepository.countByAccountStatus("ACTIVE");
		long suspended = userRepository.countByAccountStatus("SUSPENDED");
		long pendingDrivers = driverRepository.countByApprovalStatus("PENDING");
		long approvedDrivers = driverRepository.countByApprovalStatus("APPROVED");
		long rejectedDrivers = driverRepository.countByApprovalStatus("REJECTED");
		return new UserStatisticsResponse(
				total, customers, drivers, active, suspended,
				pendingDrivers, approvedDrivers, rejectedDrivers);
	}
}
