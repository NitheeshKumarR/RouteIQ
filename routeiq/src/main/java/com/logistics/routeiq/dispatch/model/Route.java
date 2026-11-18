package com.logistics.routeiq.dispatch.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Route entity/model representing an optimized delivery route.
 * Responsibilities: Route optimization & Dispatch planning
 */
public class Route {
    private Long id;
    private String routeCode;
    private String clusterCode;
    private Long driverId;
    private String driverName;
    private Long vehicleId;
    private String vehiclePlate;
    private String zone;
    private int totalStops;
    private double totalDistanceKm;
    private int estimatedDurationMinutes;
    private String status; // "PLANNED", "ACTIVE", "COMPLETED"
    private boolean optimized;
    private List<RouteStop> stops = new ArrayList<>();

    public Route() {}

    public Route(Long id, String routeCode, String clusterCode, Long driverId, String driverName,
                 Long vehicleId, String vehiclePlate, String zone, int totalStops,
                 double totalDistanceKm, int estimatedDurationMinutes, String status,
                 boolean optimized, List<RouteStop> stops) {
        this.id = id;
        this.routeCode = routeCode;
        this.clusterCode = clusterCode;
        this.driverId = driverId;
        this.driverName = driverName;
        this.vehicleId = vehicleId;
        this.vehiclePlate = vehiclePlate;
        this.zone = zone;
        this.totalStops = totalStops;
        this.totalDistanceKm = totalDistanceKm;
        this.estimatedDurationMinutes = estimatedDurationMinutes;
        this.status = status;
        this.optimized = optimized;
        this.stops = stops != null ? stops : new ArrayList<>();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRouteCode() { return routeCode; }
    public void setRouteCode(String routeCode) { this.routeCode = routeCode; }

    public String getClusterCode() { return clusterCode; }
    public void setClusterCode(String clusterCode) { this.clusterCode = clusterCode; }

    public Long getDriverId() { return driverId; }
    public void setDriverId(Long driverId) { this.driverId = driverId; }

    public String getDriverName() { return driverName; }
    public void setDriverName(String driverName) { this.driverName = driverName; }

    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }

    public String getVehiclePlate() { return vehiclePlate; }
    public void setVehiclePlate(String vehiclePlate) { this.vehiclePlate = vehiclePlate; }

    public String getZone() { return zone; }
    public void setZone(String zone) { this.zone = zone; }

    public int getTotalStops() { return totalStops; }
    public void setTotalStops(int totalStops) { this.totalStops = totalStops; }

    public double getTotalDistanceKm() { return totalDistanceKm; }
    public void setTotalDistanceKm(double totalDistanceKm) { this.totalDistanceKm = totalDistanceKm; }

    public int getEstimatedDurationMinutes() { return estimatedDurationMinutes; }
    public void setEstimatedDurationMinutes(int estimatedDurationMinutes) { this.estimatedDurationMinutes = estimatedDurationMinutes; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isOptimized() { return optimized; }
    public void setOptimized(boolean optimized) { this.optimized = optimized; }

    public List<RouteStop> getStops() { return stops; }
    public void setStops(List<RouteStop> stops) { this.stops = stops; }
}
