package com.logistics.routeiq.dto;

import com.logistics.routeiq.entity.ParcelStatus;
import com.logistics.routeiq.entity.TrackingEvent;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

/** Response DTO for a single tracking timeline entry. */
@Data
@Builder
public class TrackingEventResponse {

    private Long id;
    private String eventType;
    private ParcelStatus status;
    private String statusLabel;
    private String description;
    private Instant occurredAt;
    private String source;

    public static TrackingEventResponse from(TrackingEvent e) {
        return TrackingEventResponse.builder()
                .id(e.getId())
                .eventType(e.getEventType())
                .status(e.getStatus())
                .statusLabel(e.getStatus().label())
                .description(e.getDescription())
                .occurredAt(e.getOccurredAt())
                .source(e.getSource())
                .build();
    }
}
