package com.logistics.routeiq.dispatch.model;

/**
 * Cluster entity/model representing parcel groupings for dispatch.
 * Responsibilities: Parcel clustering
 */
public class Cluster {
    private Long id;
    private String clusterCode;
    private String name;
    private String zone;
    private int parcelCount;
    private double centerLatitude;
    private double centerLongitude;
    private double radiusMeters;
    private String status; // "ACTIVE", "OPTIMIZED", "DISPATCHED", "PENDING"
    private String color;
    private String priority; // "HIGH", "NORMAL", "EXPRESS"

    public Cluster() {}

    public Cluster(Long id, String clusterCode, String name, String zone, int parcelCount,
                   double centerLatitude, double centerLongitude, double radiusMeters,
                   String status, String color, String priority) {
        this.id = id;
        this.clusterCode = clusterCode;
        this.name = name;
        this.zone = zone;
        this.parcelCount = parcelCount;
        this.centerLatitude = centerLatitude;
        this.centerLongitude = centerLongitude;
        this.radiusMeters = radiusMeters;
        this.status = status;
        this.color = color;
        this.priority = priority;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getClusterCode() { return clusterCode; }
    public void setClusterCode(String clusterCode) { this.clusterCode = clusterCode; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getZone() { return zone; }
    public void setZone(String zone) { this.zone = zone; }

    public int getParcelCount() { return parcelCount; }
    public void setParcelCount(int parcelCount) { this.parcelCount = parcelCount; }

    public double getCenterLatitude() { return centerLatitude; }
    public void setCenterLatitude(double centerLatitude) { this.centerLatitude = centerLatitude; }

    public double getCenterLongitude() { return centerLongitude; }
    public void setCenterLongitude(double centerLongitude) { this.centerLongitude = centerLongitude; }

    public double getRadiusMeters() { return radiusMeters; }
    public void setRadiusMeters(double radiusMeters) { this.radiusMeters = radiusMeters; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
}
