package com.logistics.routeiq.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * TrackingEvent – an immutable record of something that happened to a parcel.
 *
 * Design decisions:
 *  - Events are append-only. Status transitions always create a new event.
 *  - 'source' tells us who triggered the event: SYSTEM, DRIVER, MANAGER, CUSTOMER.
 *  - Replaying the same event is detected in ParcelService before saving.
 *  - Reassignment events use eventType=REASSIGNMENT so Member 4 (Selvamani)
 *    can record handovers without changing parcel status.
 */
@Entity
@Table(name = "tracking_events")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TrackingEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parcel_id", nullable = false)
    private Parcel parcel;

    /**
     * Semantic type of event.
     * STATUS_CHANGE | ASSIGNMENT | REASSIGNMENT | NOTE
     */
    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    /** Parcel status at the moment this event was recorded. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ParcelStatus status;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    /**
     * Who triggered the event: SYSTEM | DRIVER | MANAGER | CUSTOMER.
     */
    @Column(nullable = false, length = 50)
    @Builder.Default
    private String source = "SYSTEM";

    @PrePersist
    void onCreate() {
        if (occurredAt == null) occurredAt = Instant.now();
    }
}
