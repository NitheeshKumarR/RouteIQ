package com.logistics.routeiq.dto;

import com.logistics.routeiq.model.UserRole;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank String identifier, @NotBlank String password, UserRole role) {
}
