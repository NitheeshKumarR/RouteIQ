package com.logistics.routeiq.dispatch.model;

import java.util.List;

/**
 * Delivery analytics time range data for the Admin Dashboard.
 */
public class DeliveryAnalyticsData {
    private String selectedRange; // "7 Days", "30 Days", "90 Days"
    private List<String> labels;
    private List<Integer> deliveriesCompleted;
    private List<Double> onTimePercentage;
    private double overallEfficiency;

    public DeliveryAnalyticsData() {}

    public DeliveryAnalyticsData(String selectedRange, List<String> labels,
                                 List<Integer> deliveriesCompleted, List<Double> onTimePercentage,
                                 double overallEfficiency) {
        this.selectedRange = selectedRange;
        this.labels = labels;
        this.deliveriesCompleted = deliveriesCompleted;
        this.onTimePercentage = onTimePercentage;
        this.overallEfficiency = overallEfficiency;
    }

    public String getSelectedRange() { return selectedRange; }
    public void setSelectedRange(String selectedRange) { this.selectedRange = selectedRange; }

    public List<String> getLabels() { return labels; }
    public void setLabels(List<String> labels) { this.labels = labels; }

    public List<Integer> getDeliveriesCompleted() { return deliveriesCompleted; }
    public void setDeliveriesCompleted(List<Integer> deliveriesCompleted) { this.deliveriesCompleted = deliveriesCompleted; }

    public List<Double> getOnTimePercentage() { return onTimePercentage; }
    public void setOnTimePercentage(List<Double> onTimePercentage) { this.onTimePercentage = onTimePercentage; }

    public double getOverallEfficiency() { return overallEfficiency; }
    public void setOverallEfficiency(double overallEfficiency) { this.overallEfficiency = overallEfficiency; }
}
