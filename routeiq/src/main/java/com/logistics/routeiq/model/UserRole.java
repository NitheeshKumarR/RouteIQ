package com.logistics.routeiq.model;

/**
 * Application roles.
 * USER is the internal name stored in the DB for customer accounts.
 * The API layer maps USER → "CUSTOMER" in responses.
 * See integration-decisions.md ID-001.
 */
public enum UserRole {
	USER,     // = CUSTOMER (public facing)
	DRIVER,
	ADMIN;

	/** Returns true if this role represents a customer (end user). */
	public boolean isCustomer() {
		return this == USER;
	}

	/** Public-facing role string used in API responses. */
	public String toApiString() {
		return this == USER ? "CUSTOMER" : this.name();
	}

	/** Parse a public-facing role string (CUSTOMER maps to USER). */
	public static UserRole fromApiString(String value) {
		if (value == null) return USER;
		return switch (value.toUpperCase()) {
			case "CUSTOMER" -> USER;
			case "DRIVER" -> DRIVER;
			case "ADMIN" -> ADMIN;
			default -> USER;
		};
	}
}
