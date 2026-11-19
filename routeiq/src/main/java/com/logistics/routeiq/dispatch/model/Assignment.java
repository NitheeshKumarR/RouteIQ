package com.logistics.routeiq.dispatch.model;

/**
 * Assignment entity/model representing vehicle capacity & driver dispatch assignments.
 * Responsibilities: Vehicle-capacity checks, Initial driver/vehicle assignment
 */
public class Assignment {
    private Long id;
    private String assignmentCode;
    private Long driverId;
    private String driverName;
    private Long vehicleId;
    private String vehiclePlate;
    private String vehicleType;
    private double maxWeightKg;
    private double currentWeightKg;
    private double maxVolumeM3;
    private double currentVolumeM3;
    private int assignedParcelsCount;
    private double capacityUtilizationPercentage;
    private String status; // "OPTIMIZED", "DISPATCHED", "PENDING", "IN_TRANSIT"
    private Long clusterId;
    private String clusterName;

    public Assignment() {}

    public Assignment(Long id, String assignmentCode, Long driverId, String driverName,
                      Long vehicleId, String vehiclePlate, String vehicleType,
                      double maxWeightKg, double currentWeightKg,
                      double maxVolumeM3, double currentVolumeM3,
                      int assignedParcelsCount, double capacityUtilizationPercentage,
                      String status, Long clusterId, String clusterName) {
        this.id = id;
        this.assignmentCode = assignmentCode;
        this.driverId = driverId;
        this.driverName = driverName;
        this.vehicleId = vehicleId;
        this.vehiclePlate = vehiclePlate;
        this.vehicleType = vehicleType;
        this.maxWeightKg = maxWeightKg;
        this.currentWeightKg = currentWeightKg;
        this.maxVolumeM3 = maxVolumeM3;
        this.currentVolumeM3 = currentVolumeM3;
        this.assignedParcelsCount = assignedParcelsCount;
        this.capacityUtilizationPercentage = capacityUtilizationPercentage;
        this.status = status;
        this.clusterId = clusterId;
        this.clusterName = clusterName;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getAssignmentCode() { return assignmentCode; }
    public void setAssignmentCode(String assignmentCode) { this.assignmentCode = assignmentCode; }

    public Long getDriverId() { return driverId; }
    public void setDriverId(Long driverId) { this.driverId = driverId; }

    public String getDriverName() { return driverName; }
    public void setDriverName(String driverName) { this.driverName = driverName; }

    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }

    public String getVehiclePlate() { return vehiclePlate; }
    public void setVehiclePlate(String vehiclePlate) { this.vehiclePlate = vehiclePlate; }

    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }

    public double getMaxWeightKg() { return maxWeightKg; }
    public void setMaxWeightKg(double maxWeightKg) { this.maxWeightKg = maxWeightKg; }

    public double getCurrentWeightKg() { return currentWeightKg; }
    public void setCurrentWeightKg(double currentWeightKg) { this.currentWeightKg = currentWeightKg; }

    public double getMaxVolumeM3() { return maxVolumeM3; }
    public void setMaxVolumeM3(double maxVolumeM3) { this.maxVolumeM3 = maxVolumeM3; }

    public double getCurrentVolumeM3() { return currentVolumeM3; }
    public void setCurrentVolumeM3(double currentVolumeM3) { this.currentVolumeM3 = currentVolumeM3; }

    public int getAssignedParcelsCount() { return assignedParcelsCount; }
    public void setAssignedParcelsCount(int assignedParcelsCount) { this.assignedParcelsCount = assignedParcelsCount; }

    public double getCapacityUtilizationPercentage() { return capacityUtilizationPercentage; }
    public void setCapacityUtilizationPercentage(double capacityUtilizationPercentage) {
        this.capacityUtilizationPercentage = capacityUtilizationPercentage;
    }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getClusterId() { return clusterId; }
    public void setClusterId(Long clusterId) { this.clusterId = clusterId; }

    public String getClusterName() { return clusterName; }
    public void setClusterName(String clusterName) { this.clusterName = clusterName; }
}
