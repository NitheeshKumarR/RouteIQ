package com.logistics.routeiq.dispatch.model;

import java.util.List;

public class RouteOptimizationResult {
    private Long routeId;
    private String routeCode;
    private double originalDistanceKm;
    private double optimizedDistanceKm;
    private double distanceSavedKm;
    private int originalDurationMinutes;
    private int optimizedDurationMinutes;
    private int timeSavedMinutes;
    private double optimizationPercentage;
    private List<RouteStop> orderedStops;
    private String algorithmUsed; // e.g. "2-Opt Nearest Neighbor with Cluster Constraints"

    public RouteOptimizationResult() {}

    public RouteOptimizationResult(Long routeId, String routeCode, double originalDistanceKm,
                                   double optimizedDistanceKm, double distanceSavedKm,
                                   int originalDurationMinutes, int optimizedDurationMinutes,
                                   int timeSavedMinutes, double optimizationPercentage,
                                   List<RouteStop> orderedStops, String algorithmUsed) {
        this.routeId = routeId;
        this.routeCode = routeCode;
        this.originalDistanceKm = originalDistanceKm;
        this.optimizedDistanceKm = optimizedDistanceKm;
        this.distanceSavedKm = distanceSavedKm;
        this.originalDurationMinutes = originalDurationMinutes;
        this.optimizedDurationMinutes = optimizedDurationMinutes;
        this.timeSavedMinutes = timeSavedMinutes;
        this.optimizationPercentage = optimizationPercentage;
        this.orderedStops = orderedStops;
        this.algorithmUsed = algorithmUsed;
    }

    public Long getRouteId() { return routeId; }
    public void setRouteId(Long routeId) { this.routeId = routeId; }

    public String getRouteCode() { return routeCode; }
    public void setRouteCode(String routeCode) { this.routeCode = routeCode; }

    public double getOriginalDistanceKm() { return originalDistanceKm; }
    public void setOriginalDistanceKm(double originalDistanceKm) { this.originalDistanceKm = originalDistanceKm; }

    public double getOptimizedDistanceKm() { return optimizedDistanceKm; }
    public void setOptimizedDistanceKm(double optimizedDistanceKm) { this.optimizedDistanceKm = optimizedDistanceKm; }

    public double getDistanceSavedKm() { return distanceSavedKm; }
    public void setDistanceSavedKm(double distanceSavedKm) { this.distanceSavedKm = distanceSavedKm; }

    public int getOriginalDurationMinutes() { return originalDurationMinutes; }
    public void setOriginalDurationMinutes(int originalDurationMinutes) { this.originalDurationMinutes = originalDurationMinutes; }

    public int getOptimizedDurationMinutes() { return optimizedDurationMinutes; }
    public void setOptimizedDurationMinutes(int optimizedDurationMinutes) { this.optimizedDurationMinutes = optimizedDurationMinutes; }

    public int getTimeSavedMinutes() { return timeSavedMinutes; }
    public void setTimeSavedMinutes(int timeSavedMinutes) { this.timeSavedMinutes = timeSavedMinutes; }

    public double getOptimizationPercentage() { return optimizationPercentage; }
    public void setOptimizationPercentage(double optimizationPercentage) { this.optimizationPercentage = optimizationPercentage; }

    public List<RouteStop> getOrderedStops() { return orderedStops; }
    public void setOrderedStops(List<RouteStop> orderedStops) { this.orderedStops = orderedStops; }

    public String getAlgorithmUsed() { return algorithmUsed; }
    public void setAlgorithmUsed(String algorithmUsed) { this.algorithmUsed = algorithmUsed; }
}
