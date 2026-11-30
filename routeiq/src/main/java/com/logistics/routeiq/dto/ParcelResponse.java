package com.logistics.routeiq.dto;

import com.logistics.routeiq.entity.Parcel;
import com.logistics.routeiq.entity.ParcelStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Parcel response DTO – what the API returns to the caller.
 *
 * We deliberately exclude internal fields (database IDs for other systems,
 * raw password hashes, etc.) and shape the response to what each
 * UI view actually needs.
 */
@Data
@Builder
public class ParcelResponse {

    private Long id;
    private String trackingId;

    // Customer info (ID only – email exposed only on own-account endpoint)
    private Long customerId;
    private String customerName;

    // Recipient
    private String recipientName;
    private String recipientPhone;

    // Delivery address (snapshot)
    private String deliveryStreet;
    private String deliveryCity;
    private String deliveryState;
    private String deliveryPostal;
    private String deliveryCountry;

    // Parcel attributes
    private BigDecimal weightKg;
    private String description;
    private Instant deadline;

    // Status
    private ParcelStatus status;
    private String statusLabel;   // Human-readable label for the UI

    // Assignment (populated by Member 3 / Member 4)
    private Long assignedDriverId;
    private String assignedDriverName;

    // Timestamps
    private Instant createdAt;
    private Instant updatedAt;

    // Tracking timeline (included when fetching a single parcel or tracking view)
    private List<TrackingEventResponse> trackingEvents;

    /** Map a Parcel entity to a response DTO. */
    public static ParcelResponse from(Parcel p, boolean includeEvents) {
        return ParcelResponse.builder()
                .id(p.getId())
                .trackingId(p.getTrackingId())
                .customerId(p.getCustomer().getId())
                .customerName(p.getCustomer().getFullName())
                .recipientName(p.getRecipientName())
                .recipientPhone(p.getRecipientPhone())
                .deliveryStreet(p.getDeliveryStreet())
                .deliveryCity(p.getDeliveryCity())
                .deliveryState(p.getDeliveryState())
                .deliveryPostal(p.getDeliveryPostal())
                .deliveryCountry(p.getDeliveryCountry())
                .weightKg(p.getWeightKg())
                .description(p.getDescription())
                .deadline(p.getDeadline())
                .status(p.getStatus())
                .statusLabel(p.getStatus().label())
                .assignedDriverId(p.getAssignedDriverId())
                .assignedDriverName(p.getAssignedDriverName())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .trackingEvents(includeEvents
                        ? p.getTrackingEvents().stream()
                              .map(TrackingEventResponse::from)
                              .toList()
                        : null)
                .build();
    }
}
