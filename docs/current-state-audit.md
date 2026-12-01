# RouteIQ — Current State Audit

_Produced: 2026-11-30 on branch `feature/routeiq-integration`_

## Repository layout

| Path | Purpose |
|---|---|
| `RouteIQ/routeiq/` | Spring Boot backend (Java 17, Maven, Spring Boot 4.1.2) |
| `RouteIQ/routeiq-ui/` | React 18 + TypeScript + Vite frontend |
| `RouteIQ/docs/` | Documentation (this folder, newly created) |

## Git state

- Branch: `feature/routeiq-integration` (branched from `route-iq`)
- Uncommitted change inherited: `routeiq-ui/index.html` (modified) — preserved, not reset
- Last commit on `route-iq`: `664383b authentication and dispatch erged`

---

## Backend audit

### Package: `com.logistics.routeiq`

| Component | File | Status |
|---|---|---|
| `User` entity | `model/User.java` | ✅ Exists — missing: phone, address, createdAt, updatedAt, accountStatus |
| `Driver` entity | `model/Driver.java` | ⚠️ Partial — missing: licenseExpiry, verificationStatus, approvalStatus, rejectionReason, approvalTimestamp, approvingAdmin, emergency contact, address |
| `Role` entity | `model/Role.java` | ✅ Exists (not inspected yet) |
| `UserRole` enum | `model/UserRole.java` | ⚠️ Has USER/DRIVER/ADMIN — spec requires CUSTOMER not USER; must reconcile carefully |
| `AuthController` | `controller/AuthController.java` | ✅ Login, signup, logout — session-based (NOT JWT) |
| `AuthService` | `service/AuthService.java` | ✅ BCrypt, role assignment, driver creation on signup |
| `AdminAccount` | `config/AdminAccount.java` | ⚠️ Hardcoded password in source — must move to env var |
| `SecurityConfig` | `config/SecurityConfig.java` | ⚠️ Session-based, no JWT filter, no Bearer token; CSRF disabled only on /api/auth/** |
| `UserController` | `controller/UserController.java` | ❌ Not inspected yet |
| `CustomUserDetailsService` | `service/CustomUserDetailsService.java` | ✅ Exists |
| `ApiExceptionHandler` | `controller/ApiExceptionHandler.java` | ✅ Exists |

### Package: `com.logistics.routeiq.dispatch` (Member 3 — in-memory mocks)

| Component | Status |
|---|---|
| `Assignment` model (POJO, no JPA) | ⚠️ In-memory only — NOT persisted in DB |
| `Cluster` model (POJO, no JPA) | ⚠️ In-memory only |
| `Route`/`RouteStop` models | ⚠️ In-memory only |
| `DispatchServiceImpl` | ⚠️ All seeded mock data, no DB reads/writes |
| `DispatchController` | ✅ Routes wired to in-memory service |

### Missing backend entities (need to create)

- `Vehicle` (Member 1)
- `Parcel` + `DeliveryAddress` + `ParcelStatusHistory` (Member 2)
- `ClusterEntity` + `AssignmentEntity` + `Route` JPA entities (Member 3)
- `Incident` + `ReassignmentRequest` + `Notification` + `DeliveryEvent` (Member 4)
- JWT filter + token provider (switch from session to JWT)

---

## Frontend audit

### Pages/screens

| Screen | File | Status |
|---|---|---|
| Home/Landing | `pages/public/HomePage.tsx` | ✅ Implemented |
| Login | `pages/auth/LoginPage.tsx` | ✅ Implemented (connects to backend) |
| Signup | `pages/auth/SignupPage.tsx` | ✅ Implemented (connects to backend) |
| Profile | `pages/user/ProfilePage.tsx` | ⚠️ Exists, needs backend connection |
| Settings | `pages/user/SettingsPage.tsx` | ⚠️ Exists |
| Admin User Mgmt | `pages/admin/UserManagementPage.tsx` | ⚠️ Stub with hardcoded sample data |
| Admin Dashboard | `dispatch/AdminDashboard.tsx` | ✅ Implemented (uses mock fallback data) |
| Dispatch Studio | `dispatch/components/DispatchStudio.tsx` | ⚠️ Calls backend but falls back to mocks |
| Parcel Mgmt View | `dispatch/components/ParcelManagementView.tsx` | ❌ Not connected to backend |
| Driver Mgmt View | `dispatch/components/DriverManagementView.tsx` | ❌ Not connected to backend |
| Reassignment View | `dispatch/components/ReassignmentView.tsx` | ❌ Not connected to backend |
| Operations Map | `dispatch/components/OperationsMap.tsx` | ⚠️ Likely mock |
| Analytics View | `dispatch/components/AnalyticsView.tsx` | ⚠️ Likely mock |

### Missing frontend screens

- Customer dashboard (M2)
- My Orders (M2)
- Parcel details / tracking (M2)
- Create parcel form (M2)
- Customer analytics (M2)
- Driver Portal / Assigned Deliveries (M4)
- Incident reporting (M4)
- Admin incident management (M4)
- Admin reassignment management (M4)
- Notifications (M4)
- POD submission (M4)
- Vehicle management (M1)
- Driver approval workflow (M1)

---

## Critical issues found

1. **No JWT** — Backend uses HTTP session auth, not JWT Bearer tokens. Spec requires JWT. Must add `jjwt` dependency and JWT filter without breaking existing session-based login.
2. **Admin password hardcoded in source** — `AdminAccount.java` has literal password. Must externalize to env var.
3. **UserRole has `USER` not `CUSTOMER`** — Spec says CUSTOMER. The frontend's `AccountType` uses `'user'`. Need to decide: rename `USER` → `CUSTOMER` (requires DB migration) or keep `USER` and treat it as CUSTOMER (simpler, safer). **Decision: keep USER=CUSTOMER** for existing DB records; alias CUSTOMER=USER in API responses. Record in integration-decisions.md.
4. **All dispatch data is in-memory** — No DB persistence for clusters, assignments, routes, route stops.
5. **No parcel, incident, notification, delivery event tables** — Must create JPA entities and migrate.
6. **No Vehicle table** — Must create Vehicle entity.
7. **Driver model is minimal** — Missing approval workflow fields.
8. **Frontend has no role-based routing for DRIVER or CUSTOMER** — After login, non-admin users land on a bare profile page; Customer and Driver portals are absent.

---

## Baseline build status (pre-changes)

Backend: Compiles (target/classes present). Tests: `RouteiqApplicationTests` exists in surefire reports.

Frontend: `node_modules` present, Vite configured.

---

## Neon PostgreSQL

Connection URL pattern: `ep-quiet-base-be7jni75-pooler.c-9.us-east-2.aws.neon.tech/neondb`
Credentials: set via env vars `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`.
DDL auto: `update` (Hibernate auto-creates/updates tables — no Flyway configured).
