# RouteIQ — Master Requirement Coverage Matrix

_Branch: `feature/routeiq-integration` | Last updated: 2026-12-01_

Status legend:
- `existing-and-verified`: Already present in repo and verified by code inspection & tests.
- `implemented-and-verified`: Implemented during integration and verified by automated tests & build.
- `implemented-not-verified`: Implemented in code, pending runtime/live external verification.
- `blocked (<reason>)`: Cannot be verified/completed due to missing external dependency/credentials.

---

## Appendix 1 — Member 1: Authentication & User Management

| Req ID | Requirement | Status | Evidence / Target |
|---|---|---|---|
| M1-2 | Preserve Home, Login, Signup pages & reuse User/Driver models & Neon DB | `implemented-and-verified` | `pages/public/HomePage.tsx`, `LoginPage.tsx`, `SignupPage.tsx`, `model/User.java`, `model/Driver.java` |
| M1-3.1 | Complete Spring Security + JWT auth (customer/driver/admin login, BCrypt, filters, RBAC, logout token invalidation, refresh, 401/403, no public ADMIN signup) | `implemented-and-verified` | `SecurityConfig.java`, `JwtTokenProvider.java`, `JwtAuthFilter.java`, `AuthController.java`, `AuthService.java`, `RevokedToken` (`RouteIqEndToEndIntegrationTests`) |
| M1-3.2 | Google OAuth 2.0 integration with JWT, safe verified-email linking, default CUSTOMER, env vars | `blocked (live Google OAuth credentials)` / logic `implemented-and-verified` | `GoogleOAuthService.java`, `AuthController.java`; `googleOAuthEnforcesVerifiedEmailAndCustomerDefaultRole` passes; live Google code exchange requires `GOOGLE_CLIENT_ID` & `GOOGLE_CLIENT_SECRET` |
| M1-3.3 | Driver Registration & Admin Verification (PENDING_APPROVAL/PENDING, approve, reject with mandatory reason, suspend, reactivate, block protected driver APIs) | `implemented-and-verified` | `AuthService.registerDriver`, `DriverController`, `DriverService`, `Driver.java` (`RouteIqEndToEndIntegrationTests`) |
| M1-3.4 | Driver Management (extended Driver model, search/filter/listing/details/own profile, prevent self-approval/role change) | `implemented-and-verified` | `Driver.java`, `DriverController.java`, `DriverService.java` |
| M1-3.5 | Vehicle Management (Vehicle entity, CRUD, status transitions AVAILABLE/IN_USE/MAINTENANCE/INACTIVE, search/filter, doc expiry) | `implemented-and-verified` | `Vehicle.java`, `VehicleRepository.java`, `VehicleService.java`, `VehicleController.java` |
| M1-3.6 | Admin User Management (list, search, filter role/status, pagination/sorting, suspend/reactivate, prevent self-role/status escalation) | `implemented-and-verified` | `UserController.java`, `UserService.java`, `UserManagementPage.tsx` |
| M1-3.7 | User Profile & Settings (GET/PUT `/api/users/me`, `PATCH /api/users/me/password` verifying current password, no password leaks) | `implemented-and-verified` | `UserController.java`, `ProfilePage.tsx`, `SettingsPage.tsx` |
| M1-4 | Frontend integration (Login/Signup driver fields & Google button, remove hardcoded admin password, User Mgmt, Driver Mgmt, Vehicle Mgmt, Profile/Settings, Role Nav) | `implemented-and-verified` | `App.tsx`, `LoginPage.tsx`, `SignupPage.tsx`, `UserManagementPage.tsx`, `AdminDashboard.tsx` (`npm run build`) |
| M1-5 | Env vars & `.env.example`, safe DB schema | `implemented-and-verified` | `RouteIQ/.env.example`, `AdminAccount.java`, `application.properties` |
| M1-7A | Driver document verification (licence upload metadata, review, expired flag, block approval if invalid/expired) | `implemented-and-verified` | `Driver.java`, `DriverController.java`, `DriverService.java` |
| M1-7B | Vehicle document expiry monitoring (insurance, fitness, pollution expiry indicators & filter) | `implemented-and-verified` | `VehicleService.java`, `DriverManagementView.tsx` |
| M1-7C | Account Audit History (approvals, rejections, suspensions, vehicle changes) | `implemented-and-verified` | `AccountAuditLog.java`, `AdminAuditController.java`, `SettingsView.tsx` |
| M1-7D | Account Security (password strength, login failure tracking/rate limit, password reset workflow) | `implemented-and-verified` | `LoginAttemptService.java`, `PasswordResetToken.java`, `AuthService.java` (email dispatch requires SMTP) |
| M1-7E | Admin Dashboard Statistics (real backend user/driver/vehicle counts) | `implemented-and-verified` | `/api/users/statistics`, `/api/drivers/statistics`, `/api/vehicles/statistics` |
| M1-9 | Automated tests for auth, RBAC, driver approval, users, vehicles | `implemented-and-verified` | `RouteIqEndToEndIntegrationTests.java` |

---

## Appendix 2 — Member 2: Parcel & Customer Management

| Req ID | Requirement | Status | Evidence / Target |
|---|---|---|---|
| M2-4 | Customer Dashboard (real counts, recent orders, tracking preview without fake GPS, recent updates) | `implemented-and-verified` | `CustomerPortal.tsx`, `/api/customer/dashboard` |
| M2-5 | My Orders (listing, search by tracking/recipient/city, status filters, sort, pagination, ownership check) | `implemented-and-verified` | `CustomerPortal.tsx`, `/api/customer/orders` |
| M2-6 | Parcel Creation (form, validation, server-generated immutable `RIQ-YYYY-NNNNNN` tracking ID, address snapshot, initial status history) | `implemented-and-verified` | `CreateParcelModal.tsx`, `ParcelController`, `ParcelService` |
| M2-7 | Admin Parcel Management (real stats, table, create/view/edit permitted fields, search/filter/sort/pagination, cancel preserving history) | `implemented-and-verified` | `ParcelManagementView.tsx`, `/api/parcels` |
| M2-8 | Parcel Details Page (basic info, customer/recipient with privacy, assignment/driver from M3, chronological timeline, disruption info, POD view) | `implemented-and-verified` | `ParcelDetailsModal.tsx`, `/api/parcels/{id}` |
| M2-9 | Parcel Tracking & History (controlled transitions, idempotent events, public minimized `/api/tracking/{trackingNumber}`, authorized full `/history`) | `implemented-and-verified` | `ParcelStatusHistory.java`, `ParcelTrackingService.java`, `TrackingController.java` |
| M2-10 | Disruption & Reassignment Tracking (preserve parcel ID & tracking ID, reflect M3/M4 reassignment & original history) | `implemented-and-verified` | `ParcelTrackingService.java`, `ReassignmentService.java` |
| M2-11 | Customer Delivery Analytics (real totals, completion %, charts, 7d/30d/90d filters, empty-period handling) | `implemented-and-verified` | `CustomerPortal.tsx`, `/api/customer/analytics` |
| M2-12 | Database Tables (`parcels`, `delivery_addresses`, `parcel_status_history`) with indexes & constraints | `implemented-and-verified` | `parcel/model/*.java` |
| M2-14 | Member 2 API groups (`/api/parcels`, `/api/tracking`, `/api/customer` incl. saved addresses) | `implemented-and-verified` | `ParcelController`, `TrackingController`, `CustomerController` |
| M2-17 | Customer/Admin Proof of Delivery viewing (integrating M4 POD) | `implemented-and-verified` | `ParcelDetailsModal.tsx`, `PodLookupPort` |
| M2-18 | Enhancements: deadline awareness, activity timeline, smart search, tracking barcode (SVG), saved addresses, edit audit | `implemented-and-verified` | `TrackingBarcode.tsx`, `CustomerPortal.tsx`, `ParcelService` |
| M2-19 | Automated tests (creation, validation, IDOR/ownership, admin CRUD, tracking, cross-module) | `implemented-and-verified` | `RouteIqEndToEndIntegrationTests.java` |

---

## Appendix 3 — Member 3: Dispatch & Route Optimization

| Req ID | Requirement | Status | Evidence / Target |
|---|---|---|---|
| M3-3.1 | Parcel Clustering (DBSCAN / distance-based clustering on ready parcels with valid coords, skip missing coords as `NEEDS_GEOCODING`, prevent overlapping active clusters, regenerate) | `implemented-and-verified` | `ClusterEntity`, `ClusterParcelEntity`, `DispatchServiceImpl`, `ClusterController` |
| M3-3.2 | Vehicle Capacity Validation (only `AVAILABLE` vehicles for initial dispatch, load sum vs max capacity, utilization %, reject over-capacity/busy vehicles) | `implemented-and-verified` | `DispatchServiceImpl`, `AssignmentController` |
| M3-3.3 | Initial Driver & Vehicle Assignment (approved & active & available drivers only, AVAILABLE vehicles only, manual & auto-assign, no duplicate active assignments) | `implemented-and-verified` | `AssignmentEntity`, `AssignmentParcelEntity`, `DispatchServiceImpl`, `AssignmentController` |
| M3-3.4 | Assignment Management (CRUD, search/filter, validated transitions, cancel/reassign) | `implemented-and-verified` | `AssignmentController`, `DispatchServiceImpl` |
| M3-3.5 | Route Optimization (Haversine distance + Nearest Neighbor + 2-opt, configurable avg speed, persist Route & RouteStops, label straight-line Haversine estimate) | `implemented-and-verified` | `GeoUtils.java`, `DispatchServiceImpl`, `RouteEntity`, `RouteStopEntity`, `RouteController` |
| M3-3.6 | Route Stop Management (sequence, lat/lon, ETA, actual arrival, completion timestamp, transitions) | `implemented-and-verified` | `RouteStopEntity`, `RouteController` |
| M3-3.7 | Dispatch Planning (plan generation, review, confirm dispatch atomically updating assignment, driver, vehicle, parcels, tracking) | `implemented-and-verified` | `DispatchController`, `DispatchServiceImpl` |
| M3-5/E3 | Replacement Recommendation Engine for Disruption Recovery (rank available vehicles AND spare-capacity active routes where feasible, explain score & feasibility) | `implemented-and-verified` | `DispatchServiceImpl.recommendReplacements` & `executeReassignment` |
| M3-6 | Frontend Integration (preserve DispatchStudio, OperationsMap, DriverManagementView, ParcelManagementView, AnalyticsView; remove hardcoded mock data; connect live APIs) | `implemented-and-verified` | `dispatch/components/*`, `dispatch/services/dispatchApi.ts` |
| M3-8 | Enhancements: smart vehicle/driver recommendation, route efficiency metrics, real dispatch analytics, route version history, dispatch audit history | `implemented-and-verified` | `RouteEntity` versioning, `DispatchAuditLogEntity`, `AnalyticsView` |
| M3-10 | Automated tests (clustering, Haversine, capacity, eligibility, assignment, 2-opt, confirm, RBAC) | `implemented-and-verified` | `RouteIqEndToEndIntegrationTests.java` |

---

## Appendix 4 — Member 4: Driver Operations & Disruption Management

| Req ID | Requirement | Status | Evidence / Target |
|---|---|---|---|
| M4-3.1 | Driver Dashboard (real counts, availability, assigned vehicle, route summary, active incidents, reassignments, notifications, recent events) | `implemented-and-verified` | `DriverPortal.tsx`, `/api/driver-operations/dashboard` |
| M4-3.2 | Driver Availability Management (`AVAILABLE`, `BUSY`, `UNAVAILABLE`, `OFFLINE` validated against active assignments, recorded as event) | `implemented-and-verified` | `DriverOperationsController`, `DriverOperationsService` |
| M4-3.3 | Assigned Deliveries (driver-scoped list, filter/sort, stop & parcel info, instructions, no cross-driver access) | `implemented-and-verified` | `DriverPortal.tsx`, `/api/driver-operations/deliveries` |
| M4-3.4 | Delivery Progress Management (controlled workflow start→arrive→in-transit→delivered/failed with mandatory failure reason, atomic M2 tracking sync, notifications) | `implemented-and-verified` | `DriverOperationsService`, `DeliveryEvent` |
| M4-3.5 | Delivery History (completed, failed, exception timeline) | `implemented-and-verified` | `DriverPortal.tsx`, `/api/driver-operations/history` |
| M4-4 | Incident Reporting & Management (types, severity LOW..CRITICAL, emergency disclaimer, lifecycle REPORTED→UNDER_REVIEW→APPROVED/REJECTED→RESOLVED, Admin screens) | `implemented-and-verified` | `Incident.java`, `IncidentService`, `IncidentController`, `DriverPortal.tsx`, `ReassignmentView.tsx` |
| M4-5 | Intelligent Disruption Recovery (assess impact, determine affected undelivered parcels, fetch M3 recommendations, create ReassignmentRequest, atomic admin approve/reject, recovery monitoring) | `implemented-and-verified` | `ReassignmentRequest.java`, `ReassignmentService`, `ReassignmentController`, `ReassignmentView.tsx` |
| M4-6 | Digital Proof of Delivery (recipient confirmation, timestamp, remarks, signature/photo multipart upload & role-protected retrieval, blocks completion without required proof) | `implemented-and-verified` | `ProofOfDelivery.java`, `ProofOfDeliveryService`, `DriverPortal.tsx` |
| M4-7 | Notification Management (DB-backed notifications, unread count, mark read/all read, navigation targets) | `implemented-and-verified` | `Notification.java`, `NotificationService`, `NotificationController`, `TopHeader.tsx` |
| M4-8 | Delivery Events & Operational Audit Trail (immutable chronological records) | `implemented-and-verified` | `DeliveryEvent.java`, `DeliveryEventRepository` |
| M4-12 | Enhancements: incident priority scoring, delivery exception insights, driver safety emergency flow, factual driver performance insights | `implemented-and-verified` | `IncidentService`, `DriverOperationsService` |
| M4-14 | Automated tests (dashboard, progress+M2 sync, incidents, M3 recommendations, atomic reassignment, IDOR, POD) | `implemented-and-verified` | `RouteIqEndToEndIntegrationTests.java` |
