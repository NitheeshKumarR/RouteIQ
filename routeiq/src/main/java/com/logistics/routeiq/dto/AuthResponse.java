package com.logistics.routeiq.dto;

import lombok.Builder;
import lombok.Data;

/** Response from POST /api/auth/login */
@Data
@Builder
public class AuthResponse {
    private String token;
    private String role;
    private Long userId;
    private String fullName;
    private String email;
}
