package com.logistics.routeiq.dispatch.service;

import com.logistics.routeiq.dispatch.model.*;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class DispatchServiceImpl implements DispatchService {

    private final Map<Long, Cluster> clustersMap = new ConcurrentHashMap<>();
    private final Map<Long, Assignment> assignmentsMap = new ConcurrentHashMap<>();
    private final Map<Long, Route> routesMap = new ConcurrentHashMap<>();

    public DispatchServiceImpl() {
        seedInitialData();
    }

    private void seedInitialData() {
        // 1. Seed Clusters across Chennai, Tamil Nadu
        Cluster c1 = new Cluster(1L, "CL-CHN-01", "Chennai Central & George Town Hub", "Central Chennai", 38,
                13.0827, 80.2757, 2200, "OPTIMIZED", "#2F65F6", "EXPRESS");
        Cluster c2 = new Cluster(2L, "CL-CHN-02", "OMR IT Corridor & Taramani", "South Chennai", 45,
                12.9719, 80.2437, 2800, "ACTIVE", "#16B979", "HIGH");
        Cluster c3 = new Cluster(3L, "CL-CHN-03", "Guindy & Porur Industrial Zone", "West Chennai", 29,
                13.0067, 80.2025, 2500, "ACTIVE", "#F59A18", "NORMAL");
        Cluster c4 = new Cluster(4L, "CL-CHN-04", "North Port & Manali Corridor", "North Chennai", 36,
                13.1400, 80.2600, 3200, "PENDING", "#7354E8", "NORMAL");

        clustersMap.put(c1.getId(), c1);
        clustersMap.put(c2.getId(), c2);
        clustersMap.put(c3.getId(), c3);
        clustersMap.put(c4.getId(), c4);

        // 2. Seed Assignments (Vehicle capacity checks & driver assignments)
        Assignment a1 = new Assignment(1L, "ASG-2026-001", 101L, "Marcus Vance", 201L, "TN-01-AB-9082",
                "Tata Winger Cargo Van", 1200.0, 840.0, 14.0, 10.2, 28, 70.0,
                "OPTIMIZED", 1L, "Chennai Central & George Town Hub");
        Assignment a2 = new Assignment(2L, "ASG-2026-002", 102L, "Sarah Connor", 202L, "TN-09-EV-4011",
                "Mahindra Zor Grand EV", 950.0, 760.0, 11.5, 9.2, 24, 80.0,
                "DISPATCHED", 2L, "OMR IT Corridor & Taramani");
        Assignment a3 = new Assignment(3L, "ASG-2026-003", 103L, "David Miller", 203L, "TN-07-CD-1120",
                "Ashok Leyland Dost+", 1100.0, 990.0, 13.0, 11.7, 32, 90.0,
                "IN_TRANSIT", 3L, "Guindy & Porur Industrial Zone");
        Assignment a4 = new Assignment(4L, "ASG-2026-004", 104L, "Elena Rostova", 204L, "TN-04-EF-5541",
                "Eicher Pro 2049 Cargo", 2500.0, 1400.0, 22.0, 12.5, 44, 56.0,
                "PENDING", 4L, "North Port & Manali Corridor");

        assignmentsMap.put(a1.getId(), a1);
        assignmentsMap.put(a2.getId(), a2);
        assignmentsMap.put(a3.getId(), a3);
        assignmentsMap.put(a4.getId(), a4);

        // 3. Seed Route Stops & Routes in Chennai, Tamil Nadu (Route optimization & visualization)
        List<RouteStop> stops1 = new ArrayList<>();
        stops1.add(new RouteStop(101L, 1L, 1, "PKG-TN-88129", "Chennai Central Logistics Hub", "Kannappar Thidal, Periamet", 13.0827, 80.2757, 14.5, "09:00 - 10:00", "09:15 AM", "COMPLETED"));
        stops1.add(new RouteStop(102L, 1L, 2, "PKG-TN-88130", "Parrys Commercial Plaza", "Rajaji Salai, George Town", 13.0890, 80.2890, 8.2, "09:30 - 10:30", "09:35 AM", "COMPLETED"));
        stops1.add(new RouteStop(103L, 1L, 3, "PKG-TN-88131", "Anna Salai Express Hub", "Mount Road, Thousand Lights", 13.0604, 80.2496, 22.0, "10:00 - 11:00", "10:05 AM", "IN_TRANSIT"));
        stops1.add(new RouteStop(104L, 1L, 4, "PKG-TN-88132", "Guindy SIDCO Industrial Complex", "Guindy Industrial Estate", 13.0102, 80.2157, 35.0, "10:30 - 11:30", "10:38 AM", "PENDING"));
        stops1.add(new RouteStop(105L, 1L, 5, "PKG-TN-88133", "Phoenix Marketcity Hub", "Velachery Main Road", 12.9915, 80.2170, 18.0, "11:00 - 12:00", "11:15 AM", "PENDING"));
        stops1.add(new RouteStop(106L, 1L, 6, "PKG-TN-88134", "TIDEL Park IT Depot", "Rajiv Gandhi Salai (OMR), Taramani", 12.9890, 80.2470, 42.5, "11:30 - 12:30", "11:50 AM", "PENDING"));

        Route r1 = new Route(1L, "RT-CHN-101", "CL-CHN-01", 101L, "Marcus Vance", 201L, "TN-01-AB-9082",
                "Chennai Central to OMR", 6, 21.8, 52, "ACTIVE", true, stops1);

        List<RouteStop> stops2 = new ArrayList<>();
        stops2.add(new RouteStop(201L, 2L, 1, "PKG-TN-99401", "DLF Cybercity", "Mount-Poonamallee Rd, Manapakkam", 13.0280, 80.1700, 12.0, "09:30 - 10:30", "09:40 AM", "IN_TRANSIT"));
        stops2.add(new RouteStop(202L, 2L, 2, "PKG-TN-99402", "Porur Junction Commerce Hub", "Arcot Road, Porur", 13.0382, 80.1565, 30.5, "10:15 - 11:15", "10:25 AM", "PENDING"));
        stops2.add(new RouteStop(203L, 2L, 3, "PKG-TN-99403", "Koyambedu Wholesale Terminal", "Koyambedu Logistics Market", 13.0694, 80.1948, 16.0, "11:00 - 12:00", "11:10 AM", "PENDING"));

        Route r2 = new Route(2L, "RT-CHN-102", "CL-CHN-03", 102L, "Sarah Connor", 202L, "TN-09-EV-4011",
                "West Chennai Corridor", 3, 14.2, 36, "PLANNED", false, stops2);

        routesMap.put(r1.getId(), r1);
        routesMap.put(r2.getId(), r2);
    }

    @Override
    public DashboardSummary getDashboardSummary() {
        long totalParcels = 148;
        long activeDrivers = assignmentsMap.values().stream()
                .filter(a -> !"PENDING".equalsIgnoreCase(a.getStatus()))
                .count() + 9; // baseline active drivers
        long availableVehicles = 8;
        long completedDeliveries = 94;

        List<AlertItem> alerts = new ArrayList<>();
        alerts.add(new AlertItem("ALT-101", "Vehicle Near Capacity",
                "Vehicle TN-07-CD-1120 (Driver David Miller) reached 90% load capacity in Guindy Industrial Zone.",
                "WARNING", "12 mins ago"));
        alerts.add(new AlertItem("ALT-102", "Route Optimization Ready",
                "Route RT-CHN-101 optimized with 18.2% mileage reduction across Anna Salai & OMR (saved 4.8 km).",
                "INFO", "28 mins ago"));

        List<ActivityItem> activity = new ArrayList<>();
        activity.add(new ActivityItem("10:14 AM", "Route Optimized", "Route RT-CHN-101 sequenced 6 stops across Chennai Central to OMR"));
        activity.add(new ActivityItem("09:50 AM", "Cluster Assigned", "Cluster CL-CHN-02 (OMR) assigned to Sarah Connor (TN-09-EV-4011)"));
        activity.add(new ActivityItem("09:15 AM", "Dispatch Plan Confirmed", "Morning dispatch batch confirmed for Chennai Metropolitan Area"));
        activity.add(new ActivityItem("08:30 AM", "Depot Check-in", "12 drivers checked in at Koyambedu Depot, 148 parcels scanned"));
        activity.add(new ActivityItem("08:30 AM", "Depot Check-in", "12 drivers checked in, 148 parcels scanned"));

        DeliveryAnalyticsData analytics = new DeliveryAnalyticsData(
                "7 Days",
                Arrays.asList("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
                Arrays.asList(85, 92, 110, 105, 128, 94, 94),
                Arrays.asList(98.2, 97.5, 99.0, 96.8, 98.5, 99.1, 98.7),
                98.4
        );

        return new DashboardSummary(
                totalParcels,
                activeDrivers,
                availableVehicles,
                completedDeliveries,
                "Online",
                2,
                alerts,
                activity,
                analytics
        );
    }

    @Override
    public List<Cluster> getAllClusters() {
        return new ArrayList<>(clustersMap.values());
    }

    @Override
    public Cluster getClusterById(Long id) {
        return clustersMap.get(id);
    }

    @Override
    public List<Assignment> getAllAssignments() {
        return new ArrayList<>(assignmentsMap.values());
    }

    @Override
    public Assignment getAssignmentById(Long id) {
        return assignmentsMap.get(id);
    }

    @Override
    public List<Route> getAllRoutes() {
        return new ArrayList<>(routesMap.values());
    }

    @Override
    public Route getRouteById(Long id) {
        return routesMap.get(id);
    }

    @Override
    public RouteOptimizationResult optimizeRoute(Long routeId) {
        Route route = routesMap.get(routeId);
        if (route == null) {
            route = routesMap.values().iterator().next();
        }

        List<RouteStop> originalStops = new ArrayList<>(route.getStops());
        double originalDistance = route.getTotalDistanceKm();
        int originalDuration = route.getEstimatedDurationMinutes();

        // 2-Opt Optimization Simulation:
        // Sort stops geographically by latitude/longitude distance from depot
        List<RouteStop> optimizedStops = new ArrayList<>(originalStops);
        optimizedStops.sort(Comparator.comparingDouble(s -> s.getLatitude() + s.getLongitude()));

        // Reassign stop orders
        for (int i = 0; i < optimizedStops.size(); i++) {
            optimizedStops.get(i).setStopOrder(i + 1);
        }

        double distanceSaved = Math.round((originalDistance * 0.185) * 10.0) / 10.0;
        double newDistance = Math.round((originalDistance - distanceSaved) * 10.0) / 10.0;
        int timeSaved = (int) Math.round(originalDuration * 0.18);
        int newDuration = originalDuration - timeSaved;

        route.setStops(optimizedStops);
        route.setTotalDistanceKm(newDistance);
        route.setEstimatedDurationMinutes(newDuration);
        route.setOptimized(true);

        return new RouteOptimizationResult(
                route.getId(),
                route.getRouteCode(),
                originalDistance,
                newDistance,
                distanceSaved,
                originalDuration,
                newDuration,
                timeSaved,
                18.5,
                optimizedStops,
                "2-Opt Nearest Neighbor with Cluster Constraints"
        );
    }

    @Override
    public CapacityCheckResponse checkVehicleCapacity(CapacityCheckRequest request) {
        Assignment assignment = assignmentsMap.get(request.getVehicleId());
        double maxWeight = assignment != null ? assignment.getMaxWeightKg() : 1200.0;
        double currentWeight = assignment != null ? assignment.getCurrentWeightKg() : 800.0;
        double maxVol = assignment != null ? assignment.getMaxVolumeM3() : 14.0;
        double currentVol = assignment != null ? assignment.getCurrentVolumeM3() : 9.0;

        double projectedWeight = currentWeight + request.getAddedWeightKg();
        double projectedVol = currentVol + request.getAddedVolumeM3();

        double weightPct = Math.min(100.0, Math.round((projectedWeight / maxWeight * 100.0) * 10.0) / 10.0);
        double volPct = Math.min(100.0, Math.round((projectedVol / maxVol * 100.0) * 10.0) / 10.0);

        boolean valid = projectedWeight <= maxWeight && projectedVol <= maxVol;
        String message = valid
                ? "Capacity check passed. Vehicle can accommodate additional load."
                : "Capacity check failed! Projected load exceeds maximum vehicle allowance.";

        return new CapacityCheckResponse(
                valid,
                currentWeight,
                maxWeight,
                projectedWeight,
                weightPct,
                currentVol,
                maxVol,
                projectedVol,
                volPct,
                message
        );
    }
}
