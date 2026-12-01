# RouteIQ — Integration Decisions

_Branch: `feature/routeiq-integration` | Last updated: 2026-11-30_

## ID-001 — UserRole enum: USER vs CUSTOMER

**Conflict:** Member 2/3/4 specs say role `CUSTOMER`. Existing code uses `UserRole.USER`. Renaming the enum would require a DB migration on the `roles` table and all references.

**Decision:** Keep `UserRole.USER` internally as the CUSTOMER equivalent. The public API (UserResponse DTO) will return the string `"CUSTOMER"` when the backend role is `USER`. The frontend type `UserRole = 'USER' | 'DRIVER' | 'ADMIN'` is updated to `'CUSTOMER' | 'DRIVER' | 'ADMIN'`. This avoids destructive DB change while satisfying spec semantics. `UserRole.ADMIN` and `UserRole.DRIVER` remain as-is.

**File impact:** `UserResponse.java`, `UserRole.java` (add CUSTOMER alias), frontend `types/user.ts`.

---

## ID-002 — Auth: Session-based vs JWT

**Conflict:** Existing code uses HTTP Session + Spring Security session management. Spec requires JWT Bearer tokens (stateless).

**Decision:** Add JWT layer alongside session auth in Phase 1. The login endpoint will return both a session cookie (preserved for backward compat with existing dispatch UI) AND a `token` field in the response body. All new protected endpoints use the JWT Bearer filter. Existing dispatch endpoints remain session-protected. This is a progressive migration strategy rather than a breaking change.

**File impact:** Add `jjwt` to `pom.xml`, create `JwtTokenProvider.java`, `JwtAuthFilter.java`, update `SecurityConfig.java`, update `UserResponse.java` to include `token`.

---

## ID-003 — Admin password externalization

**Conflict:** `AdminAccount.PASSWORD` is hardcoded in source. Must externalize.

**Decision:** Read from env var `ROUTEIQ_ADMIN_PASSWORD` with fallback to the existing hardcoded value only when env var is absent AND profile is `local`. Production must have env var set. Supply `.env.example` with placeholder.

---

## ID-004 — Dispatch data persistence strategy

**Conflict:** `DispatchServiceImpl` uses in-memory Maps seeded with mock data. Spec requires Neon PostgreSQL persistence.

**Decision:** Create proper JPA entities (`ClusterEntity`, `AssignmentEntity`, `RouteEntity`, `RouteStopEntity`) in a new `dispatch.entity` package. Migrate `DispatchServiceImpl` to use JPA repositories. Keep the POJO models as DTOs/response objects. The in-memory seed data is replaced by actual DB data; the frontend mock fallback remains for graceful degradation.

---

## ID-005 — Driver-side delivery events vs Member 2 parcel status history

**Conflict:** Member 4 owns `DeliveryEvent` operational record; Member 2 owns `ParcelStatusHistory` customer-visible record. Risk of double-write or inconsistency.

**Decision:** When Member 4's `DeliveryEventService` records a delivery event, it calls `ParcelTrackingService.addTrackingEvent(parcelId, eventType, description, actorId, source)` via a shared Spring service. This single call atomically writes to `parcel_status_history`. Member 4 never writes directly to `parcel_status_history`. Idempotency ensured via unique constraint on (parcel_id, event_type, event_time rounded to second). Source field = "DRIVER_OPERATIONS".

---

## ID-006 — Reassignment atomicity

**Decision:** Reassignment approval flow in Member 4 uses `@Transactional`. Steps within the same transaction: (1) revalidate driver/vehicle availability, (2) call `AssignmentService.updateForReassignment(...)` (Member 3), (3) write `ReassignmentRequest` approval, (4) write `DeliveryEvent` entries, (5) call `ParcelTrackingService.addTrackingEvent(...)` for affected parcels, (6) create `Notification` records. If any step fails, transaction rolls back and reassignment request stays PENDING.

---

## ID-007 — Vehicle status transitions for dispatch

**Decision:** Initial dispatch (Member 3) may only use `AVAILABLE` vehicles. Vehicle is set to `IN_USE` when assignment status transitions to `DISPATCHED`. Vehicle reverts to `AVAILABLE` when assignment status transitions to `COMPLETED` or `CANCELLED`. This is enforced in `AssignmentService`. The spare-capacity-on-active-routes feature (mentioned in Master Prompt E1) is deferred to Phase 6; a note in `requirement-matrix.md` marks this as `blocked (scope-deferred)`.

---

## ID-008 — Tracking number format

**Decision:** `RIQ-YYYY-NNNNNN` (e.g. `RIQ-2026-000001`). Generated server-side using DB sequence `parcel_tracking_seq`. Unique constraint on `parcels.tracking_number`. Never reused, never client-supplied.

---

## ID-009 — Coordinate handling

**Decision:** Coordinates stored on `delivery_addresses.latitude` / `delivery_addresses.longitude` (nullable). Member 3 clustering skips parcels with null coordinates and flags them as `NEEDS_GEOCODING`. No default Chennai coordinates are invented. Admin UI shows a "Missing coordinates" badge for unresolved parcels.

---

## ID-010 — POD storage

**Decision:** POD metadata stored in a `proof_of_delivery` table (Member 4). Image/signature files stored as filesystem paths or base64 blobs only for MVP (no cloud storage configured); a `pod_file_reference` varchar column holds the path/base64 reference. Actual binary upload via multipart POST. Customer-visible POD view (Member 2) calls `/api/reassignments/pod/{parcelId}` (Member 4 endpoint).
