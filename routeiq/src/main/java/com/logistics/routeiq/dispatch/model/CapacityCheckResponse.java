package com.logistics.routeiq.dispatch.model;

public class CapacityCheckResponse {
    private boolean valid;
    private double currentWeightKg;
    private double maxWeightKg;
    private double projectedWeightKg;
    private double weightUtilizationPercentage;
    private double currentVolumeM3;
    private double maxVolumeM3;
    private double projectedVolumeM3;
    private double volumeUtilizationPercentage;
    private String message;

    public CapacityCheckResponse() {}

    public CapacityCheckResponse(boolean valid, double currentWeightKg, double maxWeightKg,
                                 double projectedWeightKg, double weightUtilizationPercentage,
                                 double currentVolumeM3, double maxVolumeM3,
                                 double projectedVolumeM3, double volumeUtilizationPercentage,
                                 String message) {
        this.valid = valid;
        this.currentWeightKg = currentWeightKg;
        this.maxWeightKg = maxWeightKg;
        this.projectedWeightKg = projectedWeightKg;
        this.weightUtilizationPercentage = weightUtilizationPercentage;
        this.currentVolumeM3 = currentVolumeM3;
        this.maxVolumeM3 = maxVolumeM3;
        this.projectedVolumeM3 = projectedVolumeM3;
        this.volumeUtilizationPercentage = volumeUtilizationPercentage;
        this.message = message;
    }

    public boolean isValid() { return valid; }
    public void setValid(boolean valid) { this.valid = valid; }

    public double getCurrentWeightKg() { return currentWeightKg; }
    public void setCurrentWeightKg(double currentWeightKg) { this.currentWeightKg = currentWeightKg; }

    public double getMaxWeightKg() { return maxWeightKg; }
    public void setMaxWeightKg(double maxWeightKg) { this.maxWeightKg = maxWeightKg; }

    public double getProjectedWeightKg() { return projectedWeightKg; }
    public void setProjectedWeightKg(double projectedWeightKg) { this.projectedWeightKg = projectedWeightKg; }

    public double getWeightUtilizationPercentage() { return weightUtilizationPercentage; }
    public void setWeightUtilizationPercentage(double weightUtilizationPercentage) {
        this.weightUtilizationPercentage = weightUtilizationPercentage;
    }

    public double getCurrentVolumeM3() { return currentVolumeM3; }
    public void setCurrentVolumeM3(double currentVolumeM3) { this.currentVolumeM3 = currentVolumeM3; }

    public double getMaxVolumeM3() { return maxVolumeM3; }
    public void setMaxVolumeM3(double maxVolumeM3) { this.maxVolumeM3 = maxVolumeM3; }

    public double getProjectedVolumeM3() { return projectedVolumeM3; }
    public void setProjectedVolumeM3(double projectedVolumeM3) { this.projectedVolumeM3 = projectedVolumeM3; }

    public double getVolumeUtilizationPercentage() { return volumeUtilizationPercentage; }
    public void setVolumeUtilizationPercentage(double volumeUtilizationPercentage) {
        this.volumeUtilizationPercentage = volumeUtilizationPercentage;
    }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
