# RouteIQ — Complete End-to-End System & Code Guide

_Version: Integrated 4-Module Release | Branch: `feature/routeiq-integration`_

This document has two parts:
- **Part 1 — Complete User & Operations Guide:** How RouteIQ works from start to finish, every screen, every button, and every form field with exact example values—written so a first-time user can operate the entire platform easily. Also includes step-by-step instructions to run the Backend and Frontend.
- **Part 2 — End-to-End Code Walkthrough (Non-Technical Friendly):** Plain-English explanation of how the code is organized and what every file/folder does from browser click to Neon PostgreSQL database and back.

---

# PART 1: COMPLETE USER & OPERATIONS GUIDE

## 1.1 What Is RouteIQ?
RouteIQ is a **Disruption-Aware Last-Mile Delivery & Reassignment System**. It connects four types of operations in one platform:
1. **Accounts & Fleet:** Customers, Drivers (verified by Admin), and Delivery Vehicles.
2. **Parcels & Tracking:** Customers book parcels, get unique `RIQ-YYYY-NNNNNN` tracking numbers, and track every step.
3. **Smart Dispatch & Routing:** Administrators group nearby parcels into geographical clusters (DBSCAN), assign eligible drivers & vehicles with capacity checks, and optimize delivery stop order (Nearest Neighbor + 2-Opt).
4. **Driver Execution & Disruption Recovery:** Drivers execute deliveries, submit Digital Proof of Delivery (POD), and report breakdowns/accidents. Administrators get intelligent replacement recommendations—including nearby active routes with spare capacity—and reassign remaining parcels without losing the original tracking number.

---

## 1.2 How to Access & Sign Up / Sign In

Open **`http://127.0.0.1:5173/`** in your browser.

### Home Page
- **Sign In:** Opens the login screen.
- **Sign Up:** Opens the registration screen.

### Creating a New Customer Account
1. Click **Sign Up** and select the **User** tab.
2. Fill in the form:
   - **Full / Display name:** e.g., `Ananya Rao`
   - **Username:** 3–50 characters, unique (e.g., `ananya_r`)
   - **Email address:** valid email (e.g., `ananya@example.com`)
   - **Phone number:** e.g., `+91 9876543210`
   - **Password:** minimum 8 characters, **must contain at least 1 uppercase letter, 1 lowercase letter, and 1 number** (e.g., `RouteIQ@2026`)
   - **Confirm password:** must match Password
3. Click **Create account**. Your customer account is immediately `ACTIVE` and you can sign in.

### Creating a New Driver Account
1. Click **Sign Up** and select the **Driver** tab.
2. Fill in the form:
   - **Full / Display name, Username, Email, Phone number, Password, Confirm password** (same rules as above).
   - **Driving licence number \*:** mandatory (e.g., `TN-01-20260012345`)
   - **Licence expiry date:** pick a **future** date (expired dates are rejected).
   - **Address:** e.g., `42 Mount Road, Chennai`
   - **Emergency contact:** e.g., `+91 9876500001`
3. Click **Submit driver application**.
4. **Important:** New drivers start with status **`PENDING_APPROVAL`**. If you log in before an Admin approves you, you will see your **Application Status** screen where you can upload your licence document (`.pdf`, `.png`, `.jpg`, `.jpeg`, max 5 MB), and operational delivery tabs remain locked until Admin approval.

### Signing In (Customer, Driver, or Admin)
1. On **Sign In**, pick your account tab (**User**, **Driver**, or **Admin**).
2. Enter your **Email or username** and **Password**.
   - **Built-in Admin login:** username `admin` (or email `admin@routeiq.com`) and the password configured in `ROUTEIQ_ADMIN_PASSWORD` / `application.properties`.
3. Optional:
   - **Continue with Google:** Works when `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` are configured on the server; new Google users default to Customer.
   - **Forgot password?:** Enter your email to request a reset token, then enter the token and new password.

---

## 1.3 Customer Portal Guide (Role: `CUSTOMER`)

Once logged in as a Customer, you see the left sidebar with 8 sections:

### 1. Dashboard
- Shows live counts of your **Total Orders**, **Pending / Assigned**, **In Transit**, **Delivered**, and **Delayed / Exception** parcels.
- Lists **Recent Orders** (click **Details** to inspect) and **Recent Tracking Updates**.
- Click **`+ Create Parcel`** to book a shipment.

### 2. Creating a Parcel (`+ Create Parcel`)
Fill out the popup form:
- **Recipient Name \*:** e.g., `Karthik Subramanian`
- **Recipient Phone \*:** 7–20 characters (`+`, digits, spaces, `-`, `()`), e.g., `+91 9876543210`
- **Recipient Email:** optional, e.g., `karthik@example.com`
- **Category:** `General`, `Electronics`, `Documents`, `Fragile`, or `Medical`
- **Parcel Description \*:** e.g., `Laptop & Accessories`
- **Weight (kg) \*:** must be greater than `0` (max `5000`), e.g., `4.5`
- **Delivery Deadline \*:** pick a **future** date and time
- **Address:** Either select an existing **Saved Address**, OR enter:
  - **Address Line 1 \*:** e.g., `15 Anna Salai`
  - **Address Line 2 / Landmark:** optional (e.g., `Near Spencer Plaza`)
  - **City \*:** e.g., `Chennai`
  - **State:** e.g., `Tamil Nadu`
  - **Postal Code \*:** 4–20 characters, e.g., `600002`
  - **Country:** defaults to `India`
  - **Latitude & Longitude (optional):** decimal coordinates (e.g., Latitude `13.0604`, Longitude `80.2496`). *Tip: If you enter one, you must enter both. Parcels with coordinates can be automatically clustered for dispatch; parcels without coordinates show a "Missing Coordinates" badge until an Admin sets them.*
- **Special Delivery Instructions:** optional, e.g., `Call upon arrival`
- Click **Create Parcel**. The system generates a permanent tracking number like **`RIQ-2026-000001`**.

### 3. My Orders & Parcel Details
- Filter by status (`Created`, `Assigned`, `In Transit`, `Out for Delivery`, `Reassignment Pending`, `Reassigned`, `Delivered`, `Delayed`, `Cancelled`), search by tracking number/recipient/city, sort, and paginate.
- Click **View Details** on any parcel to see:
  - Status badges, deadline status (`ON_TRACK`, `DUE_SOON`, `OVERDUE`, `COMPLETED`), and **Barcode**.
  - Recipient & delivery address details.
  - Assigned driver & vehicle plate (once dispatched).
  - **Digital Proof of Delivery** (once delivered, including recipient confirmation, remarks, and photo/signature link if uploaded).
  - Full chronological **Tracking Timeline**.
  - **Cancel Parcel** button (available to customers while status is `CREATED`).

### 4. Track Shipment, Analytics, Saved Addresses, Notifications, Profile & Settings
- **Track Shipment:** Enter any tracking ID (e.g., `RIQ-2026-000001`) to view the shipment timeline and barcode.
- **Analytics:** Switch between **Last 7 Days**, **Last 30 Days**, and **Last 90 Days** to view completion rate and daily created/delivered bars.
- **Saved Addresses:** Save frequently used delivery addresses (Label, Address Line 1, City, State, Postal Code, Country) for quick reuse when creating parcels.
- **Notifications:** View delivery alerts and mark them read.
- **Profile & Settings:** Update your display name, phone, and address, or change your password (requires entering your current password).

---

## 1.4 Admin Dashboard Guide (Role: `ADMIN`)

### 1. Dashboard & Dispatch Optimization Console
- **Top KPI Cards:** Live counts of Total Parcels, Active Drivers, Available Vehicles, and Completed Deliveries.
- **Operations Map:** Interactive OpenStreetMap showing real generated cluster circles and optimized route stops.
- **Dispatch Optimization Console (End-to-End Dispatch Workflow):**
  1. **Generate Clusters (DBSCAN):** Groups all `CREATED` parcels that have valid Latitude/Longitude coordinates into geographical clusters. Any parcels missing coordinates are safely skipped and counted.
  2. **Auto-Assign Ready Clusters** *or* **Manual Cluster Assignment:**
     - Pick a Cluster → pick an **Eligible Driver** (`APPROVED` + `ACTIVE` + `AVAILABLE`) → pick a **Suitable Vehicle** (`AVAILABLE` + capacity ≥ cluster weight) → click **Assign**.
  3. **Optimize Route (2-Opt):** Select an assignment and click **Optimize Route (2-Opt)** to sequence stops using Nearest Neighbor + 2-Opt Haversine distance minimization.
  4. **Confirm Dispatch:** Transitions the assignment to `DISPATCHED`, reserves the vehicle as `IN_USE`, and updates all parcels to `IN_TRANSIT`.
  5. **Vehicle Capacity Validation:** Test adding extra weight/volume to any active vehicle to check utilization % before loading.

### 2. Parcel Management
- View all parcels across all customers with real status counters.
- Search, filter, sort, paginate, create parcels (requires entering target **Customer User ID**), view full details, **Set Coordinates** (Latitude/Longitude) for parcels missing geocoding, or cancel eligible parcels.

### 3. Driver & Fleet Management (3 Tabs)
- **Drivers Tab:**
  - Review `PENDING` driver applications, view uploaded licence documents, click **Approve** (verifies non-expired licence and activates account) or **Reject** (requires entering a mandatory rejection reason).
  - **Suspend** or **Reactivate** existing drivers.
- **Vehicles Tab:**
  - Click **`+ Register Vehicle`** and enter:
    - **Registration Number \*:** unique plate (e.g., `TN-01-AA-1111`)
    - **Vehicle Type \*:** `BIKE`, `THREE_WHEELER`, `VAN`, `TRUCK`, or `OTHER`
    - **Brand / Model / Year:** e.g., `Tata`, `Ace`, `2024` (1980 to next year)
    - **Max Capacity (kg) \*:** positive number (e.g., `1000`)
    - **Insurance / Fitness / Pollution Expiry Dates:** optional dates; the table flags `Expired Doc!` or `Expiring Soon` (within 30 days).
  - Move available vehicles to `MAINTENANCE`, back to `AVAILABLE`, or `INACTIVE` (vehicles currently `IN_USE` on an active route cannot be deactivated until the route finishes).
- **Active Assignments Tab:** Monitor live payload weight & capacity progress bars per deployed driver/vehicle.

### 4. User Management
- Search all users by name/username/email, filter by role (`CUSTOMER`, `DRIVER`, `ADMIN`) or status (`ACTIVE`, `PENDING_APPROVAL`, `REJECTED`, `SUSPENDED`), and **Suspend** or **Reactivate** accounts.

### 5. Reassignment (Incidents & Intelligent Disruption Recovery)
- **Reported Incidents Queue:** View driver-submitted breakdowns, accidents, blockages, and exceptions sorted by priority score.
- Click an incident to:
  - **Mark Under Review**, **Approve Incident**, **Reject Incident** (mandatory reason), or **Mark Resolved**.
- **Member 3 Replacement Recommendations:** For blocking incidents linked to an active assignment, RouteIQ automatically lists ranked candidates:
  - **`Dedicated Available`:** Unused `AVAILABLE` vehicles paired with `AVAILABLE` approved drivers.
  - **`Active Route Spare Capacity`:** Healthy `IN_USE` vehicles already on the road that have remaining payload capacity and low detour distance.
- Select a candidate and click **Create & Approve Reassignment** to atomically transfer undelivered parcels, recalculate the replacement route, update customer tracking (keeping the original `RIQ-YYYY-NNNNNN` number), and notify both drivers. Or click **Reject Reassignment** with a mandatory reason to keep the original assignment unchanged.

### 6. Analytics & Settings
- **Analytics:** Real dispatch counts, average Haversine route distance, average vehicle utilization %, 7-day delivery volume, parcel breakdown, and incident exception insights.
- **Settings:** Administrator Security Audit Trail showing all approvals, rejections, suspensions, and vehicle changes.

---

## 1.5 Driver Portal Guide (Role: `DRIVER`)

1. **Driver Dashboard:** View assigned/pending/in-progress/completed counts, active vehicle & route code, and switch your operational availability (`AVAILABLE`, `BUSY`, `UNAVAILABLE`, `OFFLINE`). *(You cannot switch to `AVAILABLE` or `OFFLINE` while actively executing a `DISPATCHED`/`IN_PROGRESS` route.)*
2. **Assigned Deliveries:** View your stop-ordered parcels with recipient name, phone, address, weight, ETA, and instructions:
   - **Start Route:** Marks assignment `IN_PROGRESS` and parcels `OUT_FOR_DELIVERY`.
   - **Arrived:** Marks the route stop `ARRIVED`.
   - **Complete + POD:** Opens the **Digital Proof of Delivery** form. You **must** enter **Recipient Name** and keep **Recipient confirmed parcel handoff** checked (plus optional remarks and signature/photo upload `.png`/`.jpg`/`.pdf`, max 5 MB).
   - **Failed:** Requires entering a mandatory failure reason; logs exception and notifies Admin.
3. **Report Disruption:** Select Incident Type (`VEHICLE_BREAKDOWN`, `ROAD_ACCIDENT`, `ROAD_BLOCKAGE`, `VEHICLE_DAMAGE`, `MEDICAL_EMERGENCY`, `DELIVERY_EXCEPTION`, `OTHER`), Severity (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`), Current Location, Description, and whether it blocks remaining deliveries. *(Includes safety notice that RouteIQ does not replace emergency services.)*
4. **My Incidents & Recovery:** Track incident review decisions and reassignment status.
5. **Notifications & Delivery History:** Read operational alerts, inspect your chronological Delivery Event log, and view factual completion/on-time stats.

---

## 1.6 How to Run Frontend & Backend

### Prerequisites
- **Java 21** (`JAVA_HOME` pointing to JDK 21)
- **Node.js 20+** and `npm`
- **Neon PostgreSQL** configured in `RouteIQ/routeiq/src/main/resources/application-local.properties` (or via environment variables from `RouteIQ/.env.example`)

### Start Backend (Spring Boot on port `8080`)
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
$env:SPRING_PROFILES_ACTIVE = "local"
cd RouteIQ\routeiq
.\mvnw.cmd spring-boot:run
```

### Start Frontend (React + Vite on port `5173`)
```powershell
cd RouteIQ\routeiq-ui
npm install
npm run dev
```
Open **`http://127.0.0.1:5173/`** in your browser.

---

# PART 2: END-TO-END CODE WALKTHROUGH (PLAIN-ENGLISH GUIDE)

Think of RouteIQ like a well-organized delivery company with three buildings:
1. **The Storefront (`RouteIQ/routeiq-ui/`):** Everything the user sees and clicks in the web browser (written in React + TypeScript).
2. **The Operations Office (`RouteIQ/routeiq/`):** The Java Spring Boot server that checks permissions, runs business rules, calculates routes, and coordinates updates.
3. **The Filing Cabinet (Neon PostgreSQL):** The cloud database where every user, parcel, cluster, route, incident, and proof of delivery is permanently saved.

---

## 2.1 How a Button Click Travels End-to-End
1. You click a button in the browser (for example, **Create Parcel**).
2. The React page calls a helper in `src/services/` (e.g., `parcelApi.ts`), which uses `apiClient.ts` to attach your **JWT security badge** (`Authorization: Bearer ...`) and send an HTTP request to `/api/parcels`.
3. Vite forwards `/api/*` to the Java Spring Boot server on port `8080`.
4. **Security Gate (`JwtAuthFilter` + `SecurityConfig`):** Checks your JWT badge, verifies your account is not suspended or logged out, and checks your role (`ADMIN`, `DRIVER`, or `USER`/`CUSTOMER`).
5. **Reception Desk (`*Controller.java`):** Validates the form fields (e.g., weight > 0) and hands the request to a Service.
6. **Business Brain (`*Service.java`):** Runs the real logic (generates `RIQ-2026-000001`, runs DBSCAN clustering, or executes an atomic reassignment).
7. **Filing Clerks (`*Repository.java` + `*Entity`):** Saves and reads rows from Neon PostgreSQL tables.
8. The result travels back as JSON, and the React screen updates immediately.

---

## 2.2 Backend Code Map (`RouteIQ/routeiq/src/main/java/com/logistics/routeiq/`)

### A. Security, Startup & Shared Configuration (`config/` & `controller/` & `service/`)
- **`RouteiqApplication.java`**: The main switch that starts the Spring Boot server.
- **`SchemaRepairRunner.java` & `db/migration/V2__reconcile_schema.sql`**: On startup against PostgreSQL, safely adds any new columns with default values so existing Neon database rows are never broken or deleted.
- **`PasswordConfig.java`**: Provides the BCrypt password scrambler so plain-text passwords are never stored in the database.
- **`AdminAccount.java`**: Loads the built-in administrator password from environment/properties (`ROUTEIQ_ADMIN_PASSWORD`).
- **`JwtTokenProvider.java` & `JwtAuthFilter.java`**: Creates digital login badges (JWT tokens with unique IDs) and checks them on every incoming API request.
- **`TokenRevocationService.java` & `RevokedToken.java`**: Remembers logged-out tokens in the database so a signed-out token can never be reused.
- **`LoginAttemptService.java`**: Rate-limits repeated failed login attempts to protect against brute-force guessing.
- **`DriverEligibilityGuard.java`**: Security check ensuring a driver cannot open delivery, incident, or reassignment APIs until an Admin approves their account.
- **`SecurityConfig.java`**: Master rulebook defining which roles (`ADMIN`, `DRIVER`, `USER`) can call which `/api/...` URLs.
- **`ApiExceptionHandler.java`**: Translates Java errors into clean, readable JSON messages (`400`, `401`, `403`, `404`, `409`) without leaking server internals.
- **`AuthController.java`, `AuthService.java`, `GoogleOAuthService.java`, `CustomUserDetailsService.java`**: Handle customer/driver signup, login, logout, token refresh, password reset, and Google OAuth verified-email sign-in.
- **`UserController.java`, `UserService.java`, `DriverController.java`, `DriverService.java`, `VehicleController.java`, `VehicleService.java`, `AdminAuditController.java`, `AccountAuditService.java`**: Manage user profiles, passwords, user suspension, driver licence verification/documents, vehicle fleet/expiry alerts, and the security audit log.

### B. Member 2 — Parcels & Tracking (`parcel/`)
- **`parcel/model/`**:
  - `Parcel.java`: Stores tracking number, weight, dimensions, deadline, status, and current driver/assignment.
  - `DeliveryAddress.java`: Stores either a customer's reusable saved address OR a permanent snapshot of where a parcel was shipped (so editing a saved address later never changes old parcel history).
  - `ParcelStatusHistory.java`: The immutable customer-facing shipment timeline.
- **`parcel/repository/`**: Database interfaces (`ParcelRepository`, `DeliveryAddressRepository`, `ParcelStatusHistoryRepository`).
- **`parcel/service/`**:
  - `TrackingNumberGenerator.java`: Thread-safe generator that creates sequential unique `RIQ-YYYY-NNNNNN` codes.
  - `ParcelTrackingService.java`: Single authoritative service that records tracking events (with idempotency keys to prevent duplicates) and serves minimized non-PII public tracking vs full authorized tracking.
  - `ParcelService.java`: Handles parcel creation, editing rules, soft cancellation, customer dashboard, customer analytics, and saved addresses.
  - `PodLookupPort.java` & `AssignmentLookupPort.java`: Clean "window" interfaces allowing Parcel Details to read vehicle plates (from Member 3) and POD summaries (from Member 4) without tangling modules together.
- **`parcel/controller/`**: `ParcelController`, `TrackingController`, `CustomerController`.

### C. Member 3 — Dispatch, Clustering & Routing (`dispatch/`)
- **`dispatch/entity/`**: Database tables for `ClusterEntity`, `ClusterParcelEntity`, `AssignmentEntity`, `AssignmentParcelEntity`, `RouteEntity`, `RouteStopEntity`, and `DispatchAuditLogEntity`.
- **`dispatch/service/`**:
  - `GeoUtils.java`: Pure math module containing **Haversine distance** (straight-line km between two GPS points), **DBSCAN clustering** (grouping nearby parcels), and **Nearest Neighbor + 2-Opt optimization** (untangling route stop order).
  - `DispatchServiceImpl.java`: Orchestrates clustering, vehicle capacity checks, manual/auto assignments, route optimization & version history, dispatch confirmation, real dashboard/dispatch analytics, and **replacement candidate ranking** (`recommendReplacements`) + **reassignment execution** (`executeReassignment`).
  - `AssignmentLookupAdapter.java`: Supplies vehicle plate numbers to Member 2.
- **`dispatch/controller/`**: `DispatchController`, `ClusterController`, `AssignmentController`, `RouteController`.

### D. Member 4 — Driver Operations, Incidents, Recovery & POD (`operations/`)
- **`operations/model/`**: `Incident`, `ReassignmentRequest`, `Notification`, `DeliveryEvent`, and `ProofOfDelivery`.
- **`operations/service/`**:
  - `DriverOperationsService.java`: Driver dashboard, availability validation, stop-ordered deliveries, controlled progress updates (`ROUTE_STARTED` → `ARRIVED` → `DELIVERED` / `DELIVERY_FAILED`), synchronizing every update to Member 2's `ParcelTrackingService` and Member 4's `DeliveryEvent` log.
  - `ProofOfDeliveryService.java`: Enforces recipient confirmation, safely stores uploaded signature/photo files on disk, and restricts file downloads to Admin, owning Customer, or assigned Driver.
  - `IncidentService.java`: Records driver disruptions, calculates priority score, manages review/approve/reject/resolve lifecycle, and notifies Admins.
  - `ReassignmentService.java`: Calls Member 3 for replacement recommendations and executes **atomic (`@Transactional`) reassignment approval**—if anything fails, the database rolls back completely so no half-updated assignment is ever saved.
  - `NotificationService.java`: Database-backed in-app notification inbox and unread counters.
- **`operations/controller/`**: `DriverOperationsController`, `IncidentController`, `ReassignmentController`, `NotificationController`.

---

## 2.3 Frontend Code Map (`RouteIQ/routeiq-ui/src/`)
- **`App.tsx`**: The traffic controller. Checks if you are logged in, handles Google OAuth callbacks, and sends `ADMIN` to `AdminDashboard`, `DRIVER` to `DriverPortal`, and `CUSTOMER` to `CustomerPortal`.
- **`services/`**:
  - `apiClient.ts`: Central fetch wrapper that attaches your JWT badge and handles errors.
  - `authApi.ts`: Login, customer/driver signup, logout, Google OAuth, password reset.
  - `parcelApi.ts`: Parcel CRUD, tracking lookup, customer dashboard/orders/analytics, saved addresses.
- **`pages/`**:
  - `public/HomePage.tsx`: Landing page.
  - `auth/LoginPage.tsx` & `SignupPage.tsx`: Login & Customer/Driver registration forms.
  - `customer/CustomerPortal.tsx`: Complete Customer workspace.
  - `driver/DriverPortal.tsx`: Complete Driver workspace (plus Pending/Rejected application screen).
  - `admin/UserManagementPage.tsx`: Admin user directory & suspension controls.
  - `user/ProfilePage.tsx` & `SettingsPage.tsx`: Profile editing, driver licence doc upload, and password change.
- **`components/parcel/`**: Reusable `CreateParcelModal.tsx`, `ParcelDetailsModal.tsx`, and `TrackingBarcode.tsx`.
- **`dispatch/`**: Admin Operations workspace (`AdminDashboard.tsx`, `Sidebar.tsx`, `TopHeader.tsx`, `OperationsMap.tsx`, `DispatchStudio.tsx`, `ParcelManagementView.tsx`, `DriverManagementView.tsx`, `ReassignmentView.tsx`, `AnalyticsView.tsx`, `SettingsView.tsx`, `dispatchApi.ts`).

---

## 2.4 Automated Tests (`RouteIQ/routeiq/src/test/java/com/logistics/routeiq/`)
- **`RouteiqApplicationTests.java`**: Verifies the entire Spring Boot application and all 22 database repositories start up cleanly.
- **`RouteIqEndToEndIntegrationTests.java`**: Simulates the complete 4-member lifecycle end-to-end (Customer signup → Driver signup & pending block → Admin approval & vehicle registration → Parcel creation & IDOR check → DBSCAN clustering → Assignment & 2-Opt routing → Dispatch confirm → Driver delivery + POD → Breakdown incident → Member 3 replacement recommendation → Atomic reassignment preserving tracking number → Final delivery POD → JWT logout revocation & Google OAuth rules).
