package com.logistics.routeiq.dto;

import com.logistics.routeiq.entity.ParcelStatus;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Request body for POST /api/parcels (create) and
 * PUT /api/parcels/{id} (update allowed fields).
 *
 * The customer's ID is taken from the authenticated JWT, never from this body.
 * Tracking ID is generated server-side.
 */
@Data
public class ParcelRequest {

    // ── Recipient ────────────────────────────────────────────────────────────
    @NotBlank(message = "Recipient name is required")
    @Size(max = 100, message = "Recipient name must be 100 characters or fewer")
    private String recipientName;

    @Size(max = 20, message = "Recipient phone must be 20 characters or fewer")
    private String recipientPhone;

    // ── Delivery address ─────────────────────────────────────────────────────
    @NotBlank(message = "Delivery street is required")
    @Size(max = 300, message = "Street address must be 300 characters or fewer")
    private String deliveryStreet;

    @NotBlank(message = "Delivery city is required")
    @Size(max = 80, message = "City must be 80 characters or fewer")
    private String deliveryCity;

    @Size(max = 80)
    private String deliveryState;

    @Size(max = 20)
    private String deliveryPostal;

    @Size(max = 60)
    private String deliveryCountry;

    // ── Parcel details ───────────────────────────────────────────────────────
    @NotNull(message = "Weight is required")
    @DecimalMin(value = "0.001", message = "Weight must be greater than 0")
    @DecimalMax(value = "1000.000", message = "Weight must not exceed 1000 kg")
    private BigDecimal weightKg;

    @Size(max = 500)
    private String description;

    /** ISO-8601 deadline string sent from the frontend (e.g. 2026-12-01T18:30:00Z). */
    @NotNull(message = "Delivery deadline is required")
    @Future(message = "Delivery deadline must be in the future")
    private Instant deadline;
}
