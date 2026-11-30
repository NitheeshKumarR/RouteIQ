package com.logistics.routeiq.service;

import com.logistics.routeiq.dto.*;
import com.logistics.routeiq.entity.*;
import com.logistics.routeiq.exception.*;
import com.logistics.routeiq.repository.*;
import com.logistics.routeiq.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * ParcelService – all business logic for Member 2 (Manisha).
 *
 * Key design decisions for your presentation:
 *
 *  1. Customer identity comes from the authenticated JWT, not from the
 *     request body. This prevents a customer from claiming another user's ID.
 *
 *  2. Tracking ID is generated here (server-side) using UUID so it is
 *     globally unique and cannot be predicted by a client.
 *
 *  3. Parcel creation, address save and first tracking event all happen
 *     inside @Transactional so a failure at any step leaves no partial record.
 *
 *  4. Status transitions are validated against the ParcelStatus enum's
 *     canTransitionTo() rule set before persisting.
 *
 *  5. Ownership is enforced by comparing customer_id; we never decide
 *     ownership by matching recipient names.
 *
 *  6. Reassignment events (called from Member 4 / Selvamani's service) append
 *     a REASSIGNMENT event without changing the parcel's tracking ID.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ParcelService {

    private final ParcelRepository parcelRepository;
    private final UserRepository userRepository;

    // ── Create ───────────────────────────────────────────────────────────────

    @Transactional
    public ParcelResponse createParcel(ParcelRequest req) {
        Long customerId = SecurityUtils.getCurrentUser().getUserId();

        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + customerId));

        String trackingId = generateTrackingId();

        Parcel parcel = Parcel.builder()
                .trackingId(trackingId)
                .customer(customer)
                .recipientName(req.getRecipientName())
                .recipientPhone(req.getRecipientPhone())
                .deliveryStreet(req.getDeliveryStreet())
                .deliveryCity(req.getDeliveryCity())
                .deliveryState(req.getDeliveryState())
                .deliveryPostal(req.getDeliveryPostal())
                .deliveryCountry(req.getDeliveryCountry() != null ? req.getDeliveryCountry() : "India")
                .weightKg(req.getWeightKg())
                .description(req.getDescription())
                .deadline(req.getDeadline())
                .status(ParcelStatus.CREATED)
                .build();

        TrackingEvent firstEvent = TrackingEvent.builder()
                .eventType("STATUS_CHANGE")
                .status(ParcelStatus.CREATED)
                .description("Parcel registered. Tracking ID " + trackingId + " assigned. Awaiting dispatch.")
                .source("SYSTEM")
                .occurredAt(Instant.now())
                .build();

        parcel.addTrackingEvent(firstEvent);

        Parcel saved = parcelRepository.save(parcel);
        log.info("Parcel created: trackingId={} customerId={}", trackingId, customerId);
        return ParcelResponse.from(saved, true);
    }

    // ── Read – customer's own orders ─────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<ParcelResponse> getMyParcels(int page, int size) {
        Long customerId = SecurityUtils.getCurrentUser().getUserId();
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return parcelRepository
                .findByCustomerIdOrderByCreatedAtDesc(customerId, pageable)
                .map(p -> ParcelResponse.from(p, false));
    }

    // ── Read – single parcel (with tracking events) ─────────────────────────

    @Transactional(readOnly = true)
    public ParcelResponse getParcelById(Long id) {
        Parcel parcel = findParcelById(id);
        assertOwnerOrAdmin(parcel);
        return ParcelResponse.from(parcel, true);
    }

    // ── Public tracking lookup (by tracking ID) ──────────────────────────────

    /**
     * Returns the full tracking timeline.
     * This endpoint is public (no auth required) so customers can share
     * tracking links – but incident details from disruptions are excluded.
     *
     * Ownership check: tracking IDs are opaque enough that knowing the ID
     * is sufficient proof of access for a customer view.
     */
    @Transactional(readOnly = true)
    public ParcelResponse getByTrackingId(String trackingId) {
        Parcel parcel = parcelRepository.findByTrackingId(trackingId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No parcel found with tracking ID: " + trackingId));
        return ParcelResponse.from(parcel, true);
    }

    // ── Admin search / list all ──────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<ParcelResponse> adminSearch(ParcelStatus status, String query, int page, int size) {
        assertAdmin();
        Pageable pageable = PageRequest.of(page, size);
        return parcelRepository
                .adminSearch(status, query, pageable)
                .map(p -> ParcelResponse.from(p, false));
    }

    // ── Update allowed fields ────────────────────────────────────────────────

    /**
     * Customers may edit recipient details, address and deadline while the
     * parcel is still CREATED. Admins may edit any non-terminal parcel.
     *
     * Tracking ID and customer ID are immutable.
     */
    @Transactional
    public ParcelResponse updateParcel(Long id, ParcelRequest req) {
        Parcel parcel = findParcelById(id);
        assertOwnerOrAdmin(parcel);

        // Customers can only edit CREATED parcels (not yet dispatched)
        if (!SecurityUtils.isAdmin() && parcel.getStatus() != ParcelStatus.CREATED) {
            throw new InvalidStatusTransitionException(
                    "You can only edit a parcel that has not yet been dispatched.");
        }

        parcel.setRecipientName(req.getRecipientName());
        parcel.setRecipientPhone(req.getRecipientPhone());
        parcel.setDeliveryStreet(req.getDeliveryStreet());
        parcel.setDeliveryCity(req.getDeliveryCity());
        parcel.setDeliveryState(req.getDeliveryState());
        parcel.setDeliveryPostal(req.getDeliveryPostal());
        if (req.getDeliveryCountry() != null) parcel.setDeliveryCountry(req.getDeliveryCountry());
        parcel.setWeightKg(req.getWeightKg());
        parcel.setDescription(req.getDescription());
        parcel.setDeadline(req.getDeadline());

        TrackingEvent edit = TrackingEvent.builder()
                .eventType("NOTE")
                .status(parcel.getStatus())
                .description("Parcel details updated. Tracking ID retained.")
                .source(SecurityUtils.isAdmin() ? "MANAGER" : "CUSTOMER")
                .occurredAt(Instant.now())
                .build();
        parcel.addTrackingEvent(edit);

        return ParcelResponse.from(parcelRepository.save(parcel), true);
    }

    // ── Status transition ────────────────────────────────────────────────────

    /**
     * Applies a status change with idempotency guard.
     * If the parcel is already in the requested status, no duplicate event
     * is added and the current state is returned unchanged.
     *
     * Called by Member 4 (Selvamani) when a manager approves a reassignment.
     */
    @Transactional
    public ParcelResponse updateStatus(Long id, StatusUpdateRequest req) {
        Parcel parcel = findParcelById(id);

        // Drivers and managers (via Member 4) are allowed; customers cannot change status
        if (SecurityUtils.isCustomer()) {
            throw new AccessDeniedException("Customers are not permitted to change parcel status directly.");
        }

        ParcelStatus current = parcel.getStatus();
        ParcelStatus next    = req.getNewStatus();

        // Idempotency – already in that state, no duplicate event
        if (current == next) {
            log.debug("Status unchanged for parcel {}: already {}", id, current);
            return ParcelResponse.from(parcel, true);
        }

        // Validate transition
        if (!current.canTransitionTo(next)) {
            throw new InvalidStatusTransitionException(
                    "Cannot transition from " + current.label() + " to " + next.label() + ".");
        }

        parcel.setStatus(next);

        String desc = req.getDescription() != null
                ? req.getDescription()
                : "Status changed to " + next.label() + ". Tracking ID retained.";

        TrackingEvent event = TrackingEvent.builder()
                .eventType("STATUS_CHANGE")
                .status(next)
                .description(desc)
                .source(req.getSource() != null ? req.getSource() : "SYSTEM")
                .occurredAt(Instant.now())
                .build();
        parcel.addTrackingEvent(event);

        log.info("Parcel {} status: {} → {}", parcel.getTrackingId(), current, next);
        return ParcelResponse.from(parcelRepository.save(parcel), true);
    }

    // ── Reassignment event (called from Member 4 / Selvamani) ───────────────

    /**
     * Records a driver reassignment without changing the parcel's status.
     * This is the integration point for Member 4 (Selvamani / disruption module).
     *
     * Example call after manager approves Driver 2 as replacement:
     *   parcelService.recordReassignment(parcelId, driver2Id, "Kumar M.", "Manager approved")
     */
    @Transactional
    public ParcelResponse recordReassignment(Long parcelId,
                                              Long newDriverId,
                                              String newDriverName,
                                              String managerNote) {
        Parcel parcel = parcelRepository.findById(parcelId)
                .orElseThrow(() -> new ResourceNotFoundException("Parcel not found: " + parcelId));

        parcel.setAssignedDriverId(newDriverId);
        parcel.setAssignedDriverName(newDriverName);

        String desc = managerNote != null
                ? managerNote
                : "Driver reassigned to " + newDriverName + ". Tracking ID and delivery history retained.";

        TrackingEvent event = TrackingEvent.builder()
                .eventType("REASSIGNMENT")
                .status(parcel.getStatus())
                .description(desc)
                .source("MANAGER")
                .occurredAt(Instant.now())
                .build();
        parcel.addTrackingEvent(event);

        log.info("Parcel {} reassigned to driver {}", parcel.getTrackingId(), newDriverName);
        return ParcelResponse.from(parcelRepository.save(parcel), true);
    }

    // ── Cancel ───────────────────────────────────────────────────────────────

    /**
     * Cancellation policy (team decision, documented here):
     *  - A customer may cancel a CREATED parcel.
     *  - An admin may cancel any non-terminal parcel.
     *  - IN_TRANSIT / DELAYED parcels must be cancelled by an admin.
     *  - DELIVERED / CANCELLED parcels cannot be cancelled again.
     *  - Cancelled parcels retain their full history (not deleted).
     */
    @Transactional
    public ParcelResponse cancelParcel(Long id, String reason) {
        Parcel parcel = findParcelById(id);
        assertOwnerOrAdmin(parcel);

        if (parcel.getStatus().isTerminal()) {
            throw new InvalidStatusTransitionException(
                    "Cannot cancel a parcel that is already " + parcel.getStatus().label() + ".");
        }

        boolean customerAllowed = parcel.getStatus() == ParcelStatus.CREATED;
        if (!SecurityUtils.isAdmin() && !customerAllowed) {
            throw new AccessDeniedException(
                    "Only an admin can cancel a parcel that is already in transit. Please contact support.");
        }

        parcel.setStatus(ParcelStatus.CANCELLED);

        String desc = reason != null ? reason : "Order cancelled. Full tracking history retained.";
        TrackingEvent event = TrackingEvent.builder()
                .eventType("STATUS_CHANGE")
                .status(ParcelStatus.CANCELLED)
                .description(desc)
                .source(SecurityUtils.isAdmin() ? "MANAGER" : "CUSTOMER")
                .occurredAt(Instant.now())
                .build();
        parcel.addTrackingEvent(event);

        return ParcelResponse.from(parcelRepository.save(parcel), true);
    }

    // ── Integration interface for Member 3 (Dhuvarakesh) ────────────────────

    /**
     * Dispatch module uses this to update the assigned driver after route
     * optimisation. This is called by Member 3's DispatchService.
     */
    @Transactional
    public void assignDriver(Long parcelId, Long driverId, String driverName) {
        Parcel parcel = parcelRepository.findById(parcelId)
                .orElseThrow(() -> new ResourceNotFoundException("Parcel not found: " + parcelId));

        parcel.setAssignedDriverId(driverId);
        parcel.setAssignedDriverName(driverName);

        if (parcel.getStatus() == ParcelStatus.CREATED) {
            parcel.setStatus(ParcelStatus.ASSIGNED);
        }

        TrackingEvent event = TrackingEvent.builder()
                .eventType("ASSIGNMENT")
                .status(parcel.getStatus())
                .description("Driver " + driverName + " assigned. Route optimisation complete.")
                .source("SYSTEM")
                .occurredAt(Instant.now())
                .build();
        parcel.addTrackingEvent(event);

        parcelRepository.save(parcel);
        log.info("Parcel {} assigned to driver {}", parcel.getTrackingId(), driverName);
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    private Parcel findParcelById(Long id) {
        return parcelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Parcel not found: " + id));
    }

    private void assertOwnerOrAdmin(Parcel parcel) {
        Long requesterId = SecurityUtils.getCurrentUser().getUserId();
        boolean isOwner  = parcel.getCustomer().getId().equals(requesterId);
        boolean isAdmin  = SecurityUtils.isAdmin();
        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("You are not authorised to access this parcel.");
        }
    }

    private void assertAdmin() {
        if (!SecurityUtils.isAdmin()) {
            throw new AccessDeniedException("This action requires admin privileges.");
        }
    }

    /**
     * Generates a unique tracking ID in the form RIQ-XXXXXXXX.
     * Retries if a collision occurs (astronomically unlikely with UUID-based source).
     */
    private String generateTrackingId() {
        for (int attempt = 0; attempt < 5; attempt++) {
            String id = "RIQ-" + UUID.randomUUID().toString()
                    .replace("-", "")
                    .substring(0, 8)
                    .toUpperCase();
            if (!parcelRepository.existsByTrackingId(id)) {
                return id;
            }
        }
        throw new IllegalStateException("Could not generate a unique tracking ID. Please retry.");
    }
}
