# Member 3: Dispatch & Route Optimization

This module implements the **Dispatch & Route Optimization** system for RouteIQ according to the project distribution plan.

---

## 📌 Ownership Scope (Member 3)

| Area | Responsibilities | Artifacts |
|---|---|---|
| **Backend** | Parcel clustering, vehicle-capacity checks, initial driver/vehicle assignment, route optimization, dispatch planning | Spring Boot package `com.logistics.routeiq.dispatch.*` |
| **API Endpoints** | `/api/dispatch/dashboard`<br>`/api/clusters`<br>`/api/assignments`<br>`/api/routes`<br>`/api/routes/{id}/optimize`<br>`/api/assignments/capacity-check` | `DispatchController.java`, `DispatchService.java` |
| **Frontend** | Admin dispatch screen, vehicle assignment management, route visualization & mapping systems | `routeiq-ui/src/dispatch/*` |

---

## 🎨 UI Layout & Admin Dashboard Mapping

The React frontend UI layout is structured to match `public/Admin dashboard.jpg`:
- **Sidebar**: RouteIQ branding logo, navigation items (Dashboard [active], Parcel Management, Driver Management, Reassignment, Analytics, Settings, Logout).
- **Header**: Title, subtitle, "● Online" status indicator, unread notifications badge, and Admin profile dropdown.
- **Top 4 KPI Metrics**: Total Parcels, Active Drivers, Available Vehicles, Completed Deliveries.
- **Operations Map (Mapping System)**:
  - Vector street and river map matching the image layout with bottom-left zoom controls (+/-) and centered pin.
  - Interactive Mode toggle: Visualizes geographic cluster bounds, route stops (#1 to #6), animated delivery polylines, and clickable stop inspection tooltips.
  - Region filter dropdown.
- **Recent Alerts**: Warning badge and empty state bell illustration ("No recent Alerts", "You're all clear!").
- **Recent Activity**: Table with columns `Time | Event | Details` and empty state clock.
- **Delivery Analytics**: Time range filter pills (`7 Days`, `30 Days`, `90 Days`) and volume analytics chart.
- **Member 3 Optimization Studio**: Interactive panel to run 2-opt route optimization, test vehicle payload capacity, and inspect parcel clusters.

---

## 🚀 How to Run

### 1. Start the Spring Boot Backend
```bash
cd routeiq
# Build and run the Spring Boot application (runs on http://localhost:8080)
mvn spring-boot:run
```

Available REST Endpoints:
- `GET http://localhost:8080/api/dispatch/dashboard` - Admin Dashboard summary
- `GET http://localhost:8080/api/clusters` - Parcel clusters
- `GET http://localhost:8080/api/assignments` - Vehicle capacity & driver assignments
- `GET http://localhost:8080/api/routes` - Planned & optimized routes with stops
- `POST http://localhost:8080/api/routes/{id}/optimize` - Recompute 2-opt route
- `POST http://localhost:8080/api/assignments/capacity-check` - Validate vehicle capacity

### 2. Start the React Frontend
```bash
cd routeiq-ui
npm run dev
```

To preview Member 3's Admin Dashboard without touching `App.tsx`:
- Open [http://localhost:5173/dispatch.html](http://localhost:5173/dispatch.html)

### 3. Integrating into `App.tsx`
Whenever the team lead merges features into `App.tsx`:
```tsx
import { AdminDashboard } from './dispatch';

function App() {
  return <AdminDashboard />;
}

export default App;
```
