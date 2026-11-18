package com.logistics.routeiq.dispatch.model;

public class CapacityCheckRequest {
    private Long vehicleId;
    private double addedWeightKg;
    private double addedVolumeM3;
    private int addedParcelsCount;

    public CapacityCheckRequest() {}

    public CapacityCheckRequest(Long vehicleId, double addedWeightKg, double addedVolumeM3, int addedParcelsCount) {
        this.vehicleId = vehicleId;
        this.addedWeightKg = addedWeightKg;
        this.addedVolumeM3 = addedVolumeM3;
        this.addedParcelsCount = addedParcelsCount;
    }

    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }

    public double getAddedWeightKg() { return addedWeightKg; }
    public void setAddedWeightKg(double addedWeightKg) { this.addedWeightKg = addedWeightKg; }

    public double getAddedVolumeM3() { return addedVolumeM3; }
    public void setAddedVolumeM3(double addedVolumeM3) { this.addedVolumeM3 = addedVolumeM3; }

    public int getAddedParcelsCount() { return addedParcelsCount; }
    public void setAddedParcelsCount(int addedParcelsCount) { this.addedParcelsCount = addedParcelsCount; }
}
