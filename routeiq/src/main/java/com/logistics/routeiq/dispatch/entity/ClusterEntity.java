package com.logistics.routeiq.dispatch.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "clusters", indexes = {
		@Index(name = "idx_clusters_code", columnList = "clusterCode", unique = true),
		@Index(name = "idx_clusters_status", columnList = "status")
})
public class ClusterEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 40)
	private String clusterCode;

	@Column(nullable = false, length = 150)
	private String name;

	@Column(length = 100)
	private String zone;

	@Column(nullable = false)
	private int parcelCount;

	@Column(nullable = false)
	private double totalWeightKg;

	@Column(nullable = false)
	private double centerLatitude;

	@Column(nullable = false)
	private double centerLongitude;

	@Column(nullable = false)
	private double radiusMeters;

	/** PENDING, ACTIVE, OPTIMIZED, ASSIGNED, DISPATCHED, COMPLETED, CANCELLED */
	@Column(nullable = false, length = 30)
	private String status = "ACTIVE";

	@Column(length = 20)
	private String color = "#2F65F6";

	/** EXPRESS, HIGH, NORMAL */
	@Column(length = 20)
	private String priority = "NORMAL";

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();

	@Column
	private LocalDateTime updatedAt = LocalDateTime.now();

	@PreUpdate
	public void preUpdate() { this.updatedAt = LocalDateTime.now(); }

	public Long getId() { return id; }
	public String getClusterCode() { return clusterCode; }
	public void setClusterCode(String clusterCode) { this.clusterCode = clusterCode; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public String getZone() { return zone; }
	public void setZone(String zone) { this.zone = zone; }
	public int getParcelCount() { return parcelCount; }
	public void setParcelCount(int parcelCount) { this.parcelCount = parcelCount; }
	public double getTotalWeightKg() { return totalWeightKg; }
	public void setTotalWeightKg(double totalWeightKg) { this.totalWeightKg = totalWeightKg; }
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
	public LocalDateTime getCreatedAt() { return createdAt; }
	public LocalDateTime getUpdatedAt() { return updatedAt; }
}
