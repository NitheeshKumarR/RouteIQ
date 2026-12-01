package com.logistics.routeiq.dispatch.entity;

import com.logistics.routeiq.model.Driver;
import com.logistics.routeiq.model.Vehicle;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "assignments", indexes = {
		@Index(name = "idx_asg_code", columnList = "assignmentCode", unique = true),
		@Index(name = "idx_asg_driver_status", columnList = "driver_id, status"),
		@Index(name = "idx_asg_vehicle_status", columnList = "vehicle_id, status")
})
public class AssignmentEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 40)
	private String assignmentCode;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "cluster_id")
	private ClusterEntity cluster;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "driver_id", nullable = false)
	private Driver driver;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "vehicle_id", nullable = false)
	private Vehicle vehicle;

	/** PENDING, ASSIGNED, ROUTE_GENERATED, DISPATCHED, IN_PROGRESS, COMPLETED, CANCELLED, INTERRUPTED, REASSIGNED */
	@Column(nullable = false, length = 30)
	private String status = "ASSIGNED";

	@Column(nullable = false)
	private double totalWeightKg;

	@Column(nullable = false)
	private int assignedParcelsCount;

	@Column(nullable = false)
	private double capacityUtilizationPercentage;

	@Column
	private Long parentAssignmentId;

	@Column
	private LocalDateTime assignedAt = LocalDateTime.now();

	@Column
	private LocalDateTime dispatchedAt;

	@Column
	private LocalDateTime completedAt;

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();

	@Column
	private LocalDateTime updatedAt = LocalDateTime.now();

	@Version
	private Long version;

	@PreUpdate
	public void preUpdate() { this.updatedAt = LocalDateTime.now(); }

	public Long getId() { return id; }
	public String getAssignmentCode() { return assignmentCode; }
	public void setAssignmentCode(String assignmentCode) { this.assignmentCode = assignmentCode; }
	public ClusterEntity getCluster() { return cluster; }
	public void setCluster(ClusterEntity cluster) { this.cluster = cluster; }
	public Driver getDriver() { return driver; }
	public void setDriver(Driver driver) { this.driver = driver; }
	public Vehicle getVehicle() { return vehicle; }
	public void setVehicle(Vehicle vehicle) { this.vehicle = vehicle; }
	public String getStatus() { return status; }
	public void setStatus(String status) { this.status = status; }
	public double getTotalWeightKg() { return totalWeightKg; }
	public void setTotalWeightKg(double totalWeightKg) { this.totalWeightKg = totalWeightKg; }
	public int getAssignedParcelsCount() { return assignedParcelsCount; }
	public void setAssignedParcelsCount(int assignedParcelsCount) { this.assignedParcelsCount = assignedParcelsCount; }
	public double getCapacityUtilizationPercentage() { return capacityUtilizationPercentage; }
	public void setCapacityUtilizationPercentage(double capacityUtilizationPercentage) {
		this.capacityUtilizationPercentage = capacityUtilizationPercentage;
	}
	public Long getParentAssignmentId() { return parentAssignmentId; }
	public void setParentAssignmentId(Long parentAssignmentId) { this.parentAssignmentId = parentAssignmentId; }
	public LocalDateTime getAssignedAt() { return assignedAt; }
	public void setAssignedAt(LocalDateTime assignedAt) { this.assignedAt = assignedAt; }
	public LocalDateTime getDispatchedAt() { return dispatchedAt; }
	public void setDispatchedAt(LocalDateTime dispatchedAt) { this.dispatchedAt = dispatchedAt; }
	public LocalDateTime getCompletedAt() { return completedAt; }
	public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
	public LocalDateTime getCreatedAt() { return createdAt; }
	public LocalDateTime getUpdatedAt() { return updatedAt; }
	public Long getVersion() { return version; }
}
