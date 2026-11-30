package com.logistics.routeiq.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** Request body for POST /api/auth/login (Member 1 stub). */
@Data
public class LoginRequest {
    @NotBlank @Email private String email;
    @NotBlank private String password;
}
