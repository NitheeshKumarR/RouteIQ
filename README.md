# RouteIQ — Disruption-Aware Last-Mile Reassignment System

Integrated full-stack application across all four modules:
- **Member 1:** Spring Security + JWT + Session hybrid auth, Google OAuth 2.0 boundary, Driver Approval workflow, User Management, Vehicle Fleet & Document Expiry, Account Audit Trail.
- **Member 2:** Parcels, Delivery Address Snapshots & Saved Addresses, Immutable `RIQ-YYYY-NNNNNN` Tracking Numbers, Parcel Status History, Customer Dashboard, My Orders, Tracking & Analytics.
- **Member 3:** DBSCAN Geographical Clustering, Vehicle Capacity Validation, Manual/Auto Assignment, Haversine Nearest Neighbor + 2-Opt Route Optimization, Dispatch Planning & Confirmation, Disruption Replacement Recommendation Engine (dedicated available + active-route spare capacity).
- **Member 4:** Driver Portal, Operational Availability, Delivery Progress + Digital Proof of Delivery (POD), Incident Reporting & Review, Atomic Intelligent Disruption Recovery, In-App Notifications, Delivery Event Audit Trail.

## Prerequisites
- **Java 21** (with `JAVA_HOME` set)
- **Node.js 20+** and `npm`
- **Neon PostgreSQL** (configured via environment variables or `application-local.properties`)

## Environment Configuration
Copy `RouteIQ/.env.example` values into your environment or Spring Boot run configuration:
- `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `SPRING_PROFILES_ACTIVE=local`
- `ROUTEIQ_JWT_SECRET` (32+ chars)
- `ROUTEIQ_ADMIN_PASSWORD`
- Optional Google OAuth: `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `GOOGLE_REDIRECT_URI`

## Running Backend (Spring Boot)
```powershell
cd RouteIQ/routeiq
.\mvnw.cmd spring-boot:run
```
Runs on `http://localhost:8080`.

## Running Frontend (React + Vite + TypeScript)
```powershell
cd RouteIQ/routeiq-ui
npm install
npm run dev
```
Runs on `http://localhost:5173` (proxies `/api` to `http://localhost:8080`).

## Running Automated Tests & Builds
```powershell
# Backend (H2 PostgreSQL-mode integration tests)
cd RouteIQ/routeiq
.\mvnw.cmd test

# Frontend TypeScript check & production build
cd RouteIQ/routeiq-ui
npm run build
```

## End-to-End Demo Script
1. **Customer (`custA`)**: Sign up as Customer → Sign in → Create 2 geocoded parcels → View tracking numbers (`RIQ-YYYY-NNNNNN`) in *My Orders*.
2. **Drivers (`driver1`, `driver2`)**: Sign up as Driver with licence number & expiry → Observe `PENDING_APPROVAL` status screen.
3. **Admin (`admin`)**: Sign in → *Driver Management* → Approve `driver1` and `driver2` → *Vehicles* → Register 2 vehicles (`AVAILABLE`).
4. **Dispatch**: In *Admin Dashboard → Dispatch Optimization Console*, click **Generate Clusters (DBSCAN)** → Assign cluster to `driver1` + Vehicle 1 → **Optimize Route (2-Opt)** → **Confirm Dispatch**.
5. **Driver Execution & Disruption**: Log in as `driver1` → *Assigned Deliveries* → **Start Route** → **Complete + POD** on Parcel 1 → *Report Disruption* (`VEHICLE_BREAKDOWN`, `HIGH`, blocks delivery).
6. **Intelligent Recovery**: Log in as `admin` → *Reassignment* → Inspect Member 3 replacement recommendations (`driver2` + Vehicle 2) → **Create & Approve Reassignment**.
7. **Verification**: Customer `custA` sees Parcel 2 keep its original `RIQ-YYYY-NNNNNN` tracking number with `REASSIGNED` in timeline; `driver2` completes Parcel 2 with POD; Customer sees `DELIVERED` + Digital POD.
