package com.logistics.routeiq.entity;

/**
 * Parcel lifecycle statuses for RouteIQ.
 *
 * Permitted transitions (enforced in ParcelService):
 *
 *   CREATED  → ASSIGNED | CANCELLED
 *   ASSIGNED → IN_TRANSIT | CANCELLED
 *   IN_TRANSIT → DELAYED | DELIVERED | ASSIGNED  (reassignment keeps IN_TRANSIT or goes back to ASSIGNED)
 *   DELAYED  → IN_TRANSIT | ASSIGNED | CANCELLED
 *   DELIVERED → (terminal – no further changes)
 *   CANCELLED → (terminal – no further changes)
 *
 * Presentation names for the UI: "Created", "Assigned", "In transit",
 * "Delayed", "Delivered", "Cancelled"
 */
public enum ParcelStatus {
    CREATED,
    ASSIGNED,
    IN_TRANSIT,
    DELAYED,
    DELIVERED,
    CANCELLED;

    /** Human-readable label sent to the frontend. */
    public String label() {
        return switch (this) {
            case CREATED    -> "Created";
            case ASSIGNED   -> "Assigned";
            case IN_TRANSIT -> "In transit";
            case DELAYED    -> "Delayed";
            case DELIVERED  -> "Delivered";
            case CANCELLED  -> "Cancelled";
        };
    }

    /** Returns true if the transition from this → next is allowed. */
    public boolean canTransitionTo(ParcelStatus next) {
        return switch (this) {
            case CREATED    -> next == ASSIGNED   || next == CANCELLED;
            case ASSIGNED   -> next == IN_TRANSIT || next == CANCELLED;
            case IN_TRANSIT -> next == DELAYED    || next == DELIVERED || next == ASSIGNED;
            case DELAYED    -> next == IN_TRANSIT || next == ASSIGNED  || next == CANCELLED;
            case DELIVERED, CANCELLED -> false; // terminal
        };
    }

    /** Returns true if no further status changes are allowed. */
    public boolean isTerminal() {
        return this == DELIVERED || this == CANCELLED;
    }
}
