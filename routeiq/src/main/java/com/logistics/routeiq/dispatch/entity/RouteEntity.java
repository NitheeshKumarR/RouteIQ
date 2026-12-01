package com.logistics.routeiq.dispatch.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "routes", indexes = {
		@Index(name = "idx_routes_asg", columnList = "assignment_id, versionNumber")
})
public class RouteEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 50)
	private String routeCode;

	@Column(nullable = false)
	private int versionNumber = 1;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "assignment_id", nullable = false)
	private AssignmentEntity assignment;

	@Column(nullable = false)
	private double startingLatitude;

	@Column(nullable = false)
	private double startingLongitude;

	@Column(nullable = false)
	private double totalDistanceKm;

	@Column(nullable = false)
	private double baselineDistanceKm;

	@Column(nullable = false)
	private int estimatedDurationMinutes;

	/** PLANNED, ACTIVE, SUPERSEDED, COMPLETED, CANCELLED */
	@Column(nullable = false, length = 30)
	private String status = "PLANNED";

	@Column(nullable = false)
	private boolean optimized = false;

	@Column(length = 120)
	private String optimizationAlgorithm;

	@Column(length = 255)
	private String distanceNote;

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();

	@Column
	private LocalDateTime updatedAt = LocalDateTime.now();

	@PreUpdate
	public void preUpdate() { this.updatedAt = LocalDateTime.now(); }

	public Long getId() { return id; }
	public String getRouteCode() { return routeCode; }
	public void setRouteCode(String routeCode) { this.routeCode = routeCode; }
	public int getVersionNumber() { return versionNumber; }
	public void setVersionNumber(int versionNumber) { this.versionNumber = versionNumber; }
	public AssignmentEntity getAssignment() { return assignment; }
	public void setAssignment(AssignmentEntity assignment) { this.assignment = assignment; }
	public double getStartingLatitude() { return startingLatitude; }
	public void setStartingLatitude(double startingLatitude) { this.startingLatitude = startingLatitude; }
	public double getStartingLongitude() { return startingLongitude; }
	public void setStartingLongitude(double startingLongitude) { this.startingLongitude = startingLongitude; }
	public double getTotalDistanceKm() { return totalDistanceKm; }
	public void setTotalDistanceKm(double totalDistanceKm) { this.totalDistanceKm = totalDistanceKm; }
	public double getBaselineDistanceKm() { return baselineDistanceKm; }
	public void setBaselineDistanceKm(double baselineDistanceKm) { this.baselineDistanceKm = baselineDistanceKm; }
	public int getEstimatedDurationMinutes() { return estimatedDurationMinutes; }
	public void setEstimatedDurationMinutes(int estimatedDurationMinutes) {
		this.estimatedDurationMinutes = estimatedDurationMinutes;
	}
	public String getStatus() { return status; }
	public void setStatus(String status) { this.status = status; }
	public boolean isOptimized() { return optimized; }
	public void setOptimized(boolean optimized) { this.optimized = optimized; }
	public String getOptimizationAlgorithm() { return optimizationAlgorithm; }
	public void setOptimizationAlgorithm(String optimizationAlgorithm) { this.optimizationAlgorithm = optimizationAlgorithm; }
	public String getDistanceNote() { return distanceNote; }
	public void setDistanceNote(String distanceNote) { this.distanceNote = distanceNote; }
	public LocalDateTime getCreatedAt() { return createdAt; }
	public LocalDateTime getUpdatedAt() { return updatedAt; }
}
