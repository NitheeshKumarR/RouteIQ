package com.logistics.routeiq.security;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Principal stored in the SecurityContext after JWT validation.
 * Controllers call SecurityUtils.getCurrentUser() to get this object
 * and extract the userId without touching the HTTP request directly.
 */
@Getter
@AllArgsConstructor
public class RouteIqPrincipal {
    private final Long userId;
    private final String email;
    private final String role;
}
