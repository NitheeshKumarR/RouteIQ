# RouteIQ - Member 2 frontend

## Start the app

From RouteIQ/routeiq-ui:

```powershell
npm.cmd install
npm.cmd run dev
```

Open the Local URL printed by Vite (usually http://localhost:5173).
For a production build, run `npm.cmd run build`.

## What has been implemented

- Customer dashboard styled from the supplied screenshot and existing globals.css tokens.
- My Orders: demo customer-specific orders, totals, status counts and delivery analytics.
- Search by tracking ID, recipient or city; combine search with a status filter.
- Click a tracking ID or arrow to view address, weight (in the list), deadline, driver and chronological tracking history.
- Parcel Management: all sample parcels, create form, edit form and status updates.
- Required fields, positive weight constraints, unique tracking IDs and appended history on status changes.
- Cancel a parcel by changing its status to Cancelled. Records are retained for tracking accountability.
- Recent Updates are derived from parcel events. These are not connected to Member 4's notification service.
- Analytics supports 30-day, 90-day and one-year creation windows, including cancelled parcels in the denominator.
- Responsive layout for desktop, tablet and mobile; accessible input labels and keyboard focus styles.
- Changes persist in localStorage. To restore the original sample records, remove `routeiq-parcels-v1` from browser local storage and reload.

## Files

- src/App.tsx: screens, navigation, search/filter, forms, event timeline, analytics and browser persistence.
- src/App.css: dashboard styling and responsive rules.
- src/data.ts: Parcel and Status types and six sample shipments.
- src/globals.css: existing shared design tokens, preserved.
- public/favicon.svg: RouteIQ icon.

## Demo walkthrough

1. Open My Orders and select Priya's shipment.
2. Search for Chennai or a tracking ID, then try the Delivered status filter.
3. Open Parcel Management to see all six sample parcels.
4. Select RIQ-102402 to explain the breakdown and its tracking history.
5. Edit that parcel's status to In transit to simulate the parcel update after manager approval. This does not run the reassignment algorithm.
6. Check that the tracking ID remains unchanged and a new history entry appears.
7. Create a parcel and refresh to demonstrate persistence. Use recipient Priya to include it in this demo customer's My Orders view.
8. Open Analytics and switch time windows.

## Backend handoff - proposed contract, agree as a team first

The current frontend is a standalone browser demo. No HTTP requests, authentication, live GPS, SMS, dispatch algorithm or database connection are implemented. The existing backend is still a Spring Boot starter.

Replace `readParcels` and `update` with async service calls, and load authoritative server responses rather than persisting API data in localStorage. Add loading, request failure and retry states as part of that integration. Keep the demo behind an explicit environment setting if retaining it.

| Proposed endpoint | Purpose |
| --- | --- |
| GET /api/customer/me/parcels | Authenticated customer's orders |
| GET /api/parcels | Manager's searchable parcel list, paginated |
| POST /api/parcels | Create parcel, with server-generated tracking ID |
| GET /api/parcels/{id} | Details and current assignment |
| PUT /api/parcels/{id} | Update allowed delivery details |
| PATCH /api/parcels/{id}/status | Validated status transition |
| GET /api/tracking/{trackingId} | Tracking event history |

For the demo, recipient name identifies the customer. In production, use the authenticated user's immutable customer ID. Never use a name comparison for authorization. The backend must restrict customers to their own records and manager actions to authorized roles; hiding UI controls is insufficient. Parcel Management currently remains visible to make the full Member 2 module demonstrable.

Agree on response fields: id, trackingId, customerId, recipient, delivery address, weightKg, deadline with timezone, status, driver details, history. The demo combines database ID and tracking ID into `id`; production should separate them. The demo date is a day-only deadline; production needs a precise delivery cutoff for feasibility calculations.

The backend owns tracking ID uniqueness, status-transition rules, immutable event history, authorization and transactional updates. Member 4 calls Member 2's service when a disruption affects parcel status; Member 3 provides assignment/route details. Reassigning a parcel updates assignment references, never its barcode/tracking ID.

Do not present the map as GPS: it is an explicitly labelled illustrative SVG. Actual route visualization belongs to Member 3 and live coordinates require a location data source.

## Verification

TypeScript compilation, Vite production build and ESLint pass. Automated Chrome checks verified parcel creation, edits, status history, cancellation, persistence after reload, migration of the previous demo account to Priya, combined search/status filters, analytics periods and responsive navigation, with no browser runtime errors. Open screenshots/member-2/index.html for all 18 desktop and mobile screenshots.
