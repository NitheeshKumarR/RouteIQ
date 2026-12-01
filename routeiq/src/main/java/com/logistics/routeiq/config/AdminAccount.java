package com.logistics.routeiq.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Admin account credentials loaded from environment / application properties.
 * Never commit real passwords to version control — use ROUTEIQ_ADMIN_PASSWORD env var in production.
 */
@Component
public final class AdminAccount {

	public static final String USERNAME = "admin";
	public static final String EMAIL = "admin@routeiq.com";
	public static final String DISPLAY_NAME = "RouteIQ Admin";

	private static String resolvedPassword;

	public AdminAccount(@Value("${routeiq.admin.password:}") String adminPassword) {
		AdminAccount.resolvedPassword = adminPassword;
	}

	public static String getPassword() {
		if (resolvedPassword == null || resolvedPassword.isBlank()) {
			throw new IllegalStateException(
					"Admin password is not configured. Set ROUTEIQ_ADMIN_PASSWORD or routeiq.admin.password.");
		}
		return resolvedPassword;
	}
}
