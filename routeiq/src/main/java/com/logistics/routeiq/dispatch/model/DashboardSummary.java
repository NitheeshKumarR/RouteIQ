package com.logistics.routeiq.dispatch.model;

import java.util.List;

/**
 * Complete summary model matching the Admin Dashboard layout.
 */
public class DashboardSummary {
    private long totalParcels;
    private long activeDrivers;
    private long availableVehicles;
    private long completedDeliveries;
    private String systemStatus; // "Online"
    private int unreadNotificationsCount;
    private List<AlertItem> recentAlerts;
    private List<ActivityItem> recentActivity;
    private DeliveryAnalyticsData deliveryAnalytics;

    public DashboardSummary() {}

    public DashboardSummary(long totalParcels, long activeDrivers, long availableVehicles,
                            long completedDeliveries, String systemStatus, int unreadNotificationsCount,
                            List<AlertItem> recentAlerts, List<ActivityItem> recentActivity,
                            DeliveryAnalyticsData deliveryAnalytics) {
        this.totalParcels = totalParcels;
        this.activeDrivers = activeDrivers;
        this.availableVehicles = availableVehicles;
        this.completedDeliveries = completedDeliveries;
        this.systemStatus = systemStatus;
        this.unreadNotificationsCount = unreadNotificationsCount;
        this.recentAlerts = recentAlerts;
        this.recentActivity = recentActivity;
        this.deliveryAnalytics = deliveryAnalytics;
    }

    public long getTotalParcels() { return totalParcels; }
    public void setTotalParcels(long totalParcels) { this.totalParcels = totalParcels; }

    public long getActiveDrivers() { return activeDrivers; }
    public void setActiveDrivers(long activeDrivers) { this.activeDrivers = activeDrivers; }

    public long getAvailableVehicles() { return availableVehicles; }
    public void setAvailableVehicles(long availableVehicles) { this.availableVehicles = availableVehicles; }

    public long getCompletedDeliveries() { return completedDeliveries; }
    public void setCompletedDeliveries(long completedDeliveries) { this.completedDeliveries = completedDeliveries; }

    public String getSystemStatus() { return systemStatus; }
    public void setSystemStatus(String systemStatus) { this.systemStatus = systemStatus; }

    public int getUnreadNotificationsCount() { return unreadNotificationsCount; }
    public void setUnreadNotificationsCount(int unreadNotificationsCount) { this.unreadNotificationsCount = unreadNotificationsCount; }

    public List<AlertItem> getRecentAlerts() { return recentAlerts; }
    public void setRecentAlerts(List<AlertItem> recentAlerts) { this.recentAlerts = recentAlerts; }

    public List<ActivityItem> getRecentActivity() { return recentActivity; }
    public void setRecentActivity(List<ActivityItem> recentActivity) { this.recentActivity = recentActivity; }

    public DeliveryAnalyticsData getDeliveryAnalytics() { return deliveryAnalytics; }
    public void setDeliveryAnalytics(DeliveryAnalyticsData deliveryAnalytics) { this.deliveryAnalytics = deliveryAnalytics; }
}
