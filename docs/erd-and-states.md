# RouteIQ — Unified ERD, Status Matrices, and Cross-Module Contracts

_Last updated: 2026-12-01 | Branch: `feature/routeiq-integration`_

---

## 1. Unified Entity Relationship Diagram

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : assigned_to
    USERS ||--o| DRIVERS : "profile (1:1)"
    USERS ||--o{ PARCELS : "places (customer_id)"
    USERS ||--o{ DELIVERY_ADDRESSES : "saves (customer_id)"
    USERS ||--o{ NOTIFICATIONS : "receives (recipient_user_id)"
    USERS ||--o{ ACCOUNT_AUDIT_LOGS : "acts / affected"

    DELIVERY_ADDRESSES ||--o{ PARCELS : "destination (delivery_address_id)"
    PARCELS ||--o{ PARCEL_STATUS_HISTORY : "timeline"
    PARCELS ||--o| PROOF_OF_DELIVERY : "verified_by"

    CLUSTERS ||--o{ CLUSTER_PARCELS : contains
    PARCELS ||--o{ CLUSTER_PARCELS : grouped_in

    CLUSTERS ||--o{ ASSIGNMENTS : "assigned_for"
    DRIVERS ||--o{ ASSIGNMENTS : executes
    VEHICLES ||--o{ ASSIGNMENTS : uses
    ASSIGNMENTS ||--o{ ASSIGNMENT_PARCELS : carries
    PARCELS ||--o{ ASSIGNMENT_PARCELS : included_in

    ASSIGNMENTS ||--o{ ROUTES : "versions (1:N)"
    ROUTES ||--o{ ROUTE_STOPS : sequences
    PARCELS ||--o{ ROUTE_STOPS : target_of

    DRIVERS ||--o{ INCIDENTS : reports
    ASSIGNMENTS ||--o{ INCIDENTS : affects
    VEHICLES ||--o{ INCIDENTS : involves
    INCIDENTS ||--o{ REASSIGNMENT_REQUESTS : triggers
    ASSIGNMENTS ||--o{ REASSIGNMENT_REQUESTS : "original_assignment"
    DRIVERS ||--o{ REASSIGNMENT_REQUESTS : "proposed_driver"
    VEHICLES ||--o{ REASSIGNMENT_REQUESTS : "proposed_vehicle"

    DRIVERS ||--o{ DELIVERY_EVENTS : logs
    ASSIGNMENTS ||--o{ DELIVERY_EVENTS : context
    PARCELS ||--o{ DELIVERY_EVENTS : tracks
```

---

## 2. Canonical Domain State Machines

### 2.1 User & Driver Account Lifecycle (Member 1)
- `User.enabled`: `true | false` (suspended accounts have `enabled = false` and `accountStatus = "SUSPENDED"`).
- `User.accountStatus`: `ACTIVE | PENDING_APPROVAL | REJECTED | SUSPENDED`.
- `Driver.approvalStatus`: `PENDING | APPROVED | REJECTED | SUSPENDED`.
- `Driver.status` (operational availability, controlled by Member 4 once approved): `AVAILABLE | BUSY | UNAVAILABLE | OFFLINE`.
  - Rule: Pending/Rejected/Suspended drivers can authenticate ONLY to view `/api/users/me` and `/api/drivers/me` (displaying application status/rejection reason). All operational driver endpoints (`/api/driver-operations/**`, `/api/incidents/**`, `/api/reassignments/**`) require `approvalStatus == APPROVED` AND `accountStatus == ACTIVE`. Suspended users (`!enabled` or `SUSPENDED`) are rejected at login & JWT filter.

### 2.2 Vehicle Lifecycle (Member 1 + Member 3)
- `Vehicle.status`: `AVAILABLE | IN_USE | MAINTENANCE | INACTIVE`.
  - Transitions:
    - `AVAILABLE -> IN_USE` (only by Member 3 on assignment dispatch)
    - `IN_USE -> AVAILABLE` (by Member 3 on assignment completion/cancellation, or on incident reassignment release)
    - `AVAILABLE -> MAINTENANCE | INACTIVE` (by Admin; blocked if active assignment exists)
    - `MAINTENANCE | INACTIVE -> AVAILABLE` (by Admin)

### 2.3 Parcel Lifecycle (Member 2)
- `Parcel.status`:
  - `CREATED` → `ASSIGNED` → `IN_TRANSIT` → `OUT_FOR_DELIVERY` → `DELIVERED` (terminal)
  - Disruption states: `DELAYED`, `EXCEPTION`, `REASSIGNMENT_PENDING`, `REASSIGNED` (which resume into `OUT_FOR_DELIVERY` / `IN_TRANSIT` / `DELIVERED`)
  - Cancellation: `CREATED | ASSIGNED | DELAYED` → `CANCELLED` (terminal; preserves history)
  - Guard: `DELIVERED` and `CANCELLED` are terminal and never move back to active states or get reassigned.

### 2.4 Assignment Lifecycle (Member 3)
- `AssignmentEntity.status`:
  - `PENDING` → `ASSIGNED` → `ROUTE_GENERATED` → `DISPATCHED` → `IN_PROGRESS` → `COMPLETED`
  - Cancellation: `PENDING | ASSIGNED | ROUTE_GENERATED | DISPATCHED` → `CANCELLED`
  - Disruption: `IN_PROGRESS | DISPATCHED` → `INTERRUPTED` / `REASSIGNED` / `PARTIALLY_REASSIGNED` (when parcels move to replacement assignment(s))

### 2.5 Route & Route Stop Lifecycle (Member 3)
- `RouteEntity.status`: `PLANNED | ACTIVE | SUPERSEDED | COMPLETED | CANCELLED`
- `RouteStopEntity.status`: `PENDING | ARRIVED | COMPLETED | FAILED | SKIPPED`

### 2.6 Incident Lifecycle (Member 4)
- `Incident.status`: `REPORTED` → `UNDER_REVIEW` → `APPROVED | REJECTED` → `RESOLVED`
  - Only `ADMIN` can transition out of `REPORTED`/`UNDER_REVIEW` or mark `RESOLVED`. `REJECTED` requires non-blank `adminRemarks`.

### 2.7 Reassignment Request Lifecycle (Member 4)
- `ReassignmentRequest.status`: `PENDING` → `APPROVED | REJECTED | CANCELLED`
  - Approval executes inside one `@Transactional` boundary invoking Member 3 `AssignmentService.executeReassignment(...)` and Member 2 `ParcelTrackingService.recordEvent(...)`. Failure rolls back completely.

---

## 3. Role-Based Access Control (RBAC) Matrix

| API Group | PUBLIC | CUSTOMER (`ROLE_USER`) | DRIVER (`ROLE_DRIVER`) | ADMIN (`ROLE_ADMIN`) |
|---|---|---|---|---|
| `POST /api/auth/login`, `/signup*`, `/oauth2/*` | ✅ | ✅ | ✅ | ✅ |
| `POST /api/auth/logout`, `/refresh` | - | ✅ | ✅ | ✅ |
| `GET/PUT /api/users/me*` | - | ✅ (own) | ✅ (own) | ✅ (own) |
| `GET/PATCH /api/users/**` (admin user mgmt) | - | ❌ (403) | ❌ (403) | ✅ |
| `GET/PUT /api/drivers/me` | - | ❌ (403) | ✅ (own) | ❌ |
| `GET/POST/PATCH /api/drivers/**` (mgmt/approve) | - | ❌ (403) | ❌ (403) | ✅ |
| `/api/vehicles/**` | - | ❌ (403) | ❌ (403) | ✅ |
| `/api/customer/**` | - | ✅ (own only) | ❌ (403) | ✅ |
| `POST /api/parcels`, `GET/PUT/PATCH /api/parcels/**` | - | ✅ (own only, no status override) | ✅ (assigned read-only) | ✅ |
| `GET /api/tracking/{trackingNumber}` | ✅ (minimized non-PII) | ✅ (full if owner) | ✅ (if assigned) | ✅ (full) |
| `/api/clusters/**`, `/api/dispatch/**` | - | ❌ (403) | ❌ (403) | ✅ |
| `/api/assignments/**`, `/api/routes/**` | - | ❌ (403) | ✅ (own read/stop-progress) | ✅ |
| `/api/driver-operations/**` | - | ❌ (403) | ✅ (approved & active, own only) | ✅ (overview) |
| `POST/GET /api/incidents` | - | ❌ (403) | ✅ (approved & active, own) | ✅ (all) |
| `POST/PATCH /api/incidents/{id}/review|approve|reject|resolve` | - | ❌ (403) | ❌ (403) | ✅ |
| `POST/GET /api/reassignments*` | - | ❌ (403) | ✅ (approved, own) | ✅ |
| `POST /api/reassignments/{id}/approve|reject` | - | ❌ (403) | ❌ (403) | ✅ |
| `/api/notifications/**` | - | ✅ (own) | ✅ (own) | ✅ (own) |
