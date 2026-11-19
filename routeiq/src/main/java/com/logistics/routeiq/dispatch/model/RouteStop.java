package com.logistics.routeiq.dispatch.model;

/**
 * RouteStop entity/model representing a planned stop on an optimized delivery route.
 * Responsibilities: Route optimization & Route Stops
 */
public class RouteStop {
    private Long id;
    private Long routeId;
    private int stopOrder;
    private String parcelTrackingNumber;
    private String recipientName;
    private String address;
    private double latitude;
    private double longitude;
    private double packageWeightKg;
    private String timeWindow;
    private String estimatedArrival;
    private String status; // "PENDING", "IN_TRANSIT", "COMPLETED", "FAILED"

    public RouteStop() {}

    public RouteStop(Long id, Long routeId, int stopOrder, String parcelTrackingNumber,
                     String recipientName, String address, double latitude, double longitude,
                     double packageWeightKg, String timeWindow, String estimatedArrival, String status) {
        this.id = id;
        this.routeId = routeId;
        this.stopOrder = stopOrder;
        this.parcelTrackingNumber = parcelTrackingNumber;
        this.recipientName = recipientName;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
        this.packageWeightKg = packageWeightKg;
        this.timeWindow = timeWindow;
        this.estimatedArrival = estimatedArrival;
        this.status = status;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRouteId() { return routeId; }
    public void setRouteId(Long routeId) { this.routeId = routeId; }

    public int getStopOrder() { return stopOrder; }
    public void setStopOrder(int stopOrder) { this.stopOrder = stopOrder; }

    public String getParcelTrackingNumber() { return parcelTrackingNumber; }
    public void setParcelTrackingNumber(String parcelTrackingNumber) { this.parcelTrackingNumber = parcelTrackingNumber; }

    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public double getPackageWeightKg() { return packageWeightKg; }
    public void setPackageWeightKg(double packageWeightKg) { this.packageWeightKg = packageWeightKg; }

    public String getTimeWindow() { return timeWindow; }
    public void setTimeWindow(String timeWindow) { this.timeWindow = timeWindow; }

    public String getEstimatedArrival() { return estimatedArrival; }
    public void setEstimatedArrival(String estimatedArrival) { this.estimatedArrival = estimatedArrival; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
