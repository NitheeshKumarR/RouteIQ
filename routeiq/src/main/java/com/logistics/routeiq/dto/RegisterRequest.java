package com.logistics.routeiq.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

/** Request/response for POST /api/auth/register (Member 1 stub). */
@Data
public class RegisterRequest {
    @NotBlank @Email private String email;
    @NotBlank @Size(min = 6) private String password;
    @NotBlank @Size(max = 100) private String fullName;
    @Pattern(regexp = "CUSTOMER|DRIVER|ADMIN") private String role;
}
