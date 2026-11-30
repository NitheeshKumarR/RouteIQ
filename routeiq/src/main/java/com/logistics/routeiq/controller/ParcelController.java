package com.logistics.routeiq.controller;

import com.logistics.routeiq.dto.*;
import com.logistics.routeiq.entity.ParcelStatus;
import com.logistics.routeiq.service.ParcelService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

/**
 * ParcelController – REST API for Member 2 (Manisha).
 *
 * Endpoint summary (all under /api):
 *
 *   POST   /parcels                   Create a parcel (CUSTOMER, ADMIN)
 *   GET    /customer/me/parcels       Customer's own orders (CUSTOMER)
 *   GET    /parcels/{id}              Single parcel detail (owner or ADMIN)
 *   GET    /parcels                   Admin search (ADMIN)
 *   PUT    /parcels/{id}              Update allowed fields (owner or ADMIN)
 *   PATCH  /parcels/{id}/status       Status transition (DRIVER, ADMIN)
 *   POST   /parcels/{id}/cancel       Cancel parcel (owner or ADMIN)
 *   GET    /tracking/{trackingId}     Public tracking timeline
 *
 * Authentication is enforced by JwtAuthFilter (stateless JWT).
 * Business-level access control is enforced in ParcelService.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ParcelController {

    private final ParcelService parcelService;

    // ── Create ───────────────────────────────────────────────────────────────

    @PostMapping("/parcels")
    public ResponseEntity<ParcelResponse> createParcel(@Valid @RequestBody ParcelRequest req) {
        ParcelResponse response = parcelService.createParcel(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ── Customer's own orders ─────────────────────────────────────────────────

    @GetMapping("/customer/me/parcels")
    public ResponseEntity<Page<ParcelResponse>> getMyParcels(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(parcelService.getMyParcels(page, size));
    }

    // ── Single parcel (owner or admin) ────────────────────────────────────────

    @GetMapping("/parcels/{id}")
    public ResponseEntity<ParcelResponse> getParcel(@PathVariable Long id) {
        return ResponseEntity.ok(parcelService.getParcelById(id));
    }

    // ── Admin search ─────────────────────────────────────────────────────────

    @GetMapping("/parcels")
    public ResponseEntity<Page<ParcelResponse>> adminSearch(
            @RequestParam(required = false) ParcelStatus status,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(parcelService.adminSearch(status, query, page, size));
    }

    // ── Update allowed fields ─────────────────────────────────────────────────

    @PutMapping("/parcels/{id}")
    public ResponseEntity<ParcelResponse> updateParcel(
            @PathVariable Long id,
            @Valid @RequestBody ParcelRequest req) {
        return ResponseEntity.ok(parcelService.updateParcel(id, req));
    }

    // ── Status transition ─────────────────────────────────────────────────────

    @PatchMapping("/parcels/{id}/status")
    public ResponseEntity<ParcelResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusUpdateRequest req) {
        return ResponseEntity.ok(parcelService.updateStatus(id, req));
    }

    // ── Cancel ────────────────────────────────────────────────────────────────

    @PostMapping("/parcels/{id}/cancel")
    public ResponseEntity<ParcelResponse> cancelParcel(
            @PathVariable Long id,
            @RequestParam(required = false) String reason) {
        return ResponseEntity.ok(parcelService.cancelParcel(id, reason));
    }

    // ── Public tracking ───────────────────────────────────────────────────────

    @GetMapping("/tracking/{trackingId}")
    public ResponseEntity<ParcelResponse> track(@PathVariable String trackingId) {
        return ResponseEntity.ok(parcelService.getByTrackingId(trackingId));
    }
}
