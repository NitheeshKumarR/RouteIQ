package com.logistics.routeiq.config;

import com.logistics.routeiq.model.Driver;
import com.logistics.routeiq.model.User;
import com.logistics.routeiq.repository.DriverRepository;
import com.logistics.routeiq.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Authorization guard used in @PreAuthorize expressions to verify that a DRIVER
 * has an APPROVED driver profile and ACTIVE account status before accessing
 * protected driver operations, incidents, or reassignments.
 */
@Component("driverGuard")
public class DriverEligibilityGuard {

	private final UserRepository userRepository;
	private final DriverRepository driverRepository;

	public DriverEligibilityGuard(UserRepository userRepository, DriverRepository driverRepository) {
		this.userRepository = userRepository;
		this.driverRepository = driverRepository;
	}

	public boolean isApprovedActiveOrAdmin(Authentication authentication) {
		if (authentication == null || !authentication.isAuthenticated()) {
			return false;
		}
		boolean isAdmin = authentication.getAuthorities().stream()
				.anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
		if (isAdmin) {
			return true;
		}
		User user = userRepository.findByUsernameIgnoreCase(authentication.getName()).orElse(null);
		if (user == null || !user.isEnabled() || !"ACTIVE".equalsIgnoreCase(user.getAccountStatus())) {
			return false;
		}
		Driver driver = driverRepository.findByUserId(user.getId()).orElse(null);
		return driver != null && driver.isApproved();
	}
}
