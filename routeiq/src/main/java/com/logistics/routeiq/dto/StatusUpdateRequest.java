package com.logistics.routeiq.dto;

import com.logistics.routeiq.entity.ParcelStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** Request body for PATCH /api/parcels/{id}/status */
@Data
public class StatusUpdateRequest {

    @NotNull(message = "New status is required")
    private ParcelStatus newStatus;

    private String description; // optional note to attach to the tracking event

    private String source;      // SYSTEM | DRIVER | MANAGER | CUSTOMER (defaults to SYSTEM)
}
