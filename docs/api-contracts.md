# RouteIQ — Integrated REST API Contracts

_Last updated: 2026-12-01 | Branch: `feature/routeiq-integration`_

All protected endpoints accept `Authorization: Bearer <jwt>` (and session cookie for backward compatibility).

---

## 1. Member 1 — Authentication, Users, Drivers, Vehicles

### `/api/auth`
| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/api/auth/signup` | Public | Register user (rejects `ADMIN`) |
| POST | `/api/auth/signup/customer` | Public | Register `CUSTOMER` (`USER`) |
| POST | `/api/auth/signup/driver` | Public | Register `DRIVER` (`PENDING_APPROVAL` / `PENDING`) |
| POST | `/api/auth/login` | Public | Authenticate with rate limiting; returns `UserResponse` + `token` |
| POST | `/api/auth/refresh` | Authenticated | Revokes old JWT, issues fresh JWT |
| POST | `/api/auth/logout` | Authenticated | Revokes JWT (`jti`) and invalidates session |
| GET | `/api/auth/oauth2/google/url` | Public | Returns Google OAuth authorization URL if `GOOGLE_CLIENT_ID` configured |
| POST | `/api/auth/oauth2/google` | Public | Exchanges `code` or verifies `idToken`; links verified email or creates `CUSTOMER` |
| POST | `/api/auth/forgot-password` | Public | Issues time-limited password reset token |
| POST | `/api/auth/reset-password` | Public | Resets password using token |

### `/api/users`
| Method | Path | Auth | Description |
|---|---|---|---|
| GET | `/api/users/me` | Authenticated | Own profile + role + driver approval status |
| PUT | `/api/users/me` | Authenticated | Update own displayName, phoneNumber, address |
| PATCH | `/api/users/me/password` | Authenticated | Change password (verifies current password + strength) |
| GET | `/api/users` | ADMIN | Paginated/filtered/searchable user directory |
| GET | `/api/users/statistics` | ADMIN | Real user & driver counts |
| GET | `/api/users/{id}` | ADMIN | User details |
| PUT | `/api/users/{id}` | ADMIN | Update permitted user fields |
| PATCH | `/api/users/{id}/status` | ADMIN | Suspend or reactivate account (`ACTIVE`/`SUSPENDED`) |

### `/api/drivers`
| Method | Path | Auth | Description |
|---|---|---|---|
| GET | `/api/drivers/me` | DRIVER / ADMIN | Own driver profile & verification status |
| PUT | `/api/drivers/me` | DRIVER | Update phone, address, emergencyContact, licence |
| POST | `/api/drivers/me/document` | DRIVER | Multipart licence document upload |
| GET | `/api/drivers` | ADMIN | Paginated/searchable driver list |
| GET | `/api/drivers/pending` | ADMIN | Pending driver applications |
| GET | `/api/drivers/statistics` | ADMIN | Driver counts & expired licence count |
| GET | `/api/drivers/{id}` | ADMIN | Driver details |
| GET | `/api/drivers/{id}/document` | ADMIN / Owner | Download licence document |
| POST | `/api/drivers/{id}/approve` | ADMIN | Approve driver & activate user |
| POST | `/api/drivers/{id}/reject` | ADMIN | Reject driver with mandatory `reason` |
| PATCH | `/api/drivers/{id}/status` | ADMIN | Suspend or reactivate driver |

### `/api/vehicles` & `/api/admin/audit-logs`
| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/api/vehicles` | ADMIN | Register vehicle |
| GET | `/api/vehicles` | ADMIN | Paginated/filtered/searchable fleet list |
| GET | `/api/vehicles/expiring` | ADMIN | Vehicles with expired/expiring documents |
| GET | `/api/vehicles/statistics` | ADMIN | Fleet counts by status |
| GET / PUT | `/api/vehicles/{id}` | ADMIN | Get / update vehicle |
| PATCH | `/api/vehicles/{id}/status` | ADMIN | Transition status (`AVAILABLE`/`MAINTENANCE`/`INACTIVE`) |
| DELETE | `/api/vehicles/{id}` | ADMIN | Safe deactivation (`INACTIVE`) |
| GET | `/api/admin/audit-logs` | ADMIN | Account/driver/vehicle audit trail |

---

## 2. Member 2 — Parcels, Tracking, Customer Portal

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/api/parcels` | CUSTOMER / ADMIN | Create parcel + address snapshot + `RIQ-YYYY-NNNNNN` + initial history |
| GET | `/api/parcels` | CUSTOMER / ADMIN | Paginated/searchable/sortable parcels (customer-scoped or all) |
| GET | `/api/parcels/statistics` | ADMIN | Real parcel lifecycle counts |
| GET | `/api/parcels/{id}` | Owner / Assigned Driver / ADMIN | Full parcel details, history, assignment, POD |
| PUT | `/api/parcels/{id}` | Owner (`CREATED`) / ADMIN | Update permitted fields / geocoding |
| PATCH | `/api/parcels/{id}/cancel` | Owner (`CREATED`) / ADMIN | Soft-cancel preserving history |
| GET | `/api/parcels/{id}/history` | Authorized | Chronological tracking events |
| GET | `/api/tracking/{trackingNumber}` | Public | Minimized non-PII tracking summary |
| GET | `/api/tracking/{trackingNumber}/history` | Authorized | Detailed chronological tracking events |
| GET | `/api/tracking/{trackingNumber}/status` | Public | Latest status string |
| GET | `/api/customer/dashboard` | CUSTOMER / ADMIN | Customer-scoped KPIs, recent orders, updates |
| GET | `/api/customer/orders` | CUSTOMER / ADMIN | Paginated customer orders |
| GET | `/api/customer/orders/{id}` | Owner / ADMIN | Order details |
| GET | `/api/customer/analytics` | CUSTOMER / ADMIN | Customer analytics (`?days=7|30|90`) |
| GET / POST / PUT / DELETE | `/api/customer/addresses*` | CUSTOMER / ADMIN | Saved delivery address management |

---

## 3. Member 3 — Dispatch, Clustering, Assignments, Routing

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/api/clusters/generate` | ADMIN | DBSCAN clustering on geocoded `CREATED` parcels |
| GET | `/api/clusters` | ADMIN | List clusters |
| GET | `/api/clusters/{id}` | ADMIN | Cluster details |
| GET | `/api/clusters/{id}/parcels` | ADMIN | Parcels in cluster |
| GET | `/api/clusters/{id}/vehicles` | ADMIN | Suitable `AVAILABLE` vehicles with utilization % |
| GET | `/api/clusters/{id}/drivers` | ADMIN | Eligible `APPROVED` drivers |
| GET | `/api/clusters/{id}/capacity` | ADMIN | Cluster load & capacity fit |
| PATCH | `/api/clusters/{id}/status` | ADMIN | Update cluster status |
| POST | `/api/assignments` | ADMIN | Manual driver+vehicle+cluster/parcel assignment |
| POST | `/api/assignments/auto-assign` | ADMIN | Auto-assign ready clusters |
| GET | `/api/assignments` | ADMIN / DRIVER | All assignments or driver's own |
| GET | `/api/assignments/{id}` | ADMIN / Owner Driver | Assignment details |
| GET | `/api/assignments/{id}/parcels` | ADMIN / Owner Driver | Active parcels in assignment |
| PATCH | `/api/assignments/{id}/status` | ADMIN | Validated status transition |
| POST | `/api/assignments/{id}/cancel` | ADMIN | Cancel assignment & release resources |
| POST | `/api/assignments/{id}/reassign` | ADMIN | Direct driver/vehicle reassignment |
| POST | `/api/assignments/capacity-check` | ADMIN | Validate projected vehicle payload |
| POST | `/api/routes/optimize/{assignmentId}` | ADMIN | Nearest Neighbor + 2-Opt Haversine route generation |
| POST | `/api/routes/{id}/optimize` / `reoptimize` | ADMIN | Reoptimize route (preserves version history) |
| GET | `/api/routes` | ADMIN / DRIVER | Active routes |
| GET | `/api/routes/{id}` / `/stops` / `/visualization` / `/progress` | ADMIN / DRIVER | Route details, stops, progress |
| PATCH | `/api/routes/stops/{stopId}/status` | ADMIN / Owner Driver | Update stop status |
| POST / GET | `/api/dispatch/plan` | ADMIN | Generate / retrieve dispatch plan |
| GET | `/api/dispatch/dashboard` | ADMIN | Real KPI summary, alerts, activity, 7-day analytics |
| GET | `/api/dispatch/analytics` | ADMIN | Dispatch & utilization metrics |
| POST | `/api/dispatch/{id}/confirm` | ADMIN | Confirm dispatch -> `DISPATCHED`, parcels `IN_TRANSIT` |

---

## 4. Member 4 — Driver Operations, Incidents, Reassignments, POD, Notifications

| Method | Path | Auth | Description |
|---|---|---|---|
| GET | `/api/driver-operations/dashboard` | Approved Active DRIVER | Driver KPIs, availability, route, notifications |
| PATCH | `/api/driver-operations/availability` | Approved Active DRIVER | Update `AVAILABLE`/`BUSY`/`UNAVAILABLE`/`OFFLINE` |
| GET | `/api/driver-operations/deliveries` | Approved Active DRIVER | Stop-ordered assigned deliveries |
| POST | `/api/driver-operations/deliveries/{parcelId}/progress` | Approved Active DRIVER | `ROUTE_STARTED`, `ARRIVED`, `IN_TRANSIT`, `DELIVERED` (with POD), `DELIVERY_FAILED` |
| GET | `/api/driver-operations/history` | Approved DRIVER / ADMIN | Delivery event audit trail |
| GET | `/api/driver-operations/performance` | Approved Active DRIVER | Factual completion & on-time metrics |
| GET | `/api/driver-operations/parcels/{parcelId}/pod` | Authenticated | POD metadata |
| GET | `/api/driver-operations/parcels/{parcelId}/pod/file` | Owner / Driver / ADMIN | Protected POD image/signature download |
| POST | `/api/incidents` | Approved Active DRIVER | Report disruption with severity & impact |
| GET | `/api/incidents` | Approved DRIVER / ADMIN | Driver's incidents or all incidents |
| GET | `/api/incidents/insights` | ADMIN | Recurring exception/location summary |
| PATCH | `/api/incidents/{id}/review` | ADMIN | Move to `UNDER_REVIEW` |
| POST | `/api/incidents/{id}/approve` / `reject` / `resolve` | ADMIN | Incident lifecycle decisions |
| GET | `/api/reassignments/recommendations/{incidentId}` | ADMIN | Member 3 ranked replacement candidates (`DEDICATED_AVAILABLE` & `ACTIVE_ROUTE_SPARE_CAPACITY`) |
| POST | `/api/reassignments` | Approved DRIVER / ADMIN | Create reassignment request |
| GET | `/api/reassignments` | Approved DRIVER / ADMIN | Reassignment queue & history |
| POST | `/api/reassignments/{id}/approve` | ADMIN | Atomic `@Transactional` reassignment execution + M2 tracking + notifications |
| POST | `/api/reassignments/{id}/reject` | ADMIN | Reject with mandatory reason |
| GET | `/api/notifications` | Authenticated | User's notifications |
| GET | `/api/notifications/unread-count` | Authenticated | Unread badge count |
| PATCH | `/api/notifications/{id}/read` / `/read-all` | Authenticated | Mark notification(s) read |
