package com.logistics.routeiq.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Convenience helper so any Spring-managed bean can get the
 * currently authenticated user without injecting the full context.
 *
 * Usage in a service:
 *   RouteIqPrincipal me = SecurityUtils.getCurrentUser();
 *   Long myId = me.getUserId();
 */
public final class SecurityUtils {

    private SecurityUtils() {}

    /**
     * Returns the principal for the authenticated request.
     * Throws IllegalStateException if called outside a secured context.
     */
    public static RouteIqPrincipal getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof RouteIqPrincipal principal)) {
            throw new IllegalStateException("No authenticated user in security context");
        }
        return principal;
    }

    public static boolean isAdmin() {
        return "ADMIN".equals(getCurrentUser().getRole());
    }

    public static boolean isDriver() {
        return "DRIVER".equals(getCurrentUser().getRole());
    }

    public static boolean isCustomer() {
        return "CUSTOMER".equals(getCurrentUser().getRole());
    }
}
