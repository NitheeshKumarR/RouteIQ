package com.logistics.routeiq.operations.model;

import com.logistics.routeiq.dispatch.entity.AssignmentEntity;
import com.logistics.routeiq.model.Driver;
import com.logistics.routeiq.model.Vehicle;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "incidents", indexes = {
		@Index(name = "idx_inc_status", columnList = "status"),
		@Index(name = "idx_inc_driver", columnList = "driver_id")
})
public class Incident {

	public enum IncidentType {
		VEHICLE_BREAKDOWN, ROAD_ACCIDENT, ROAD_BLOCKAGE, VEHICLE_DAMAGE,
		MEDICAL_EMERGENCY, DELIVERY_EXCEPTION, OTHER
	}

	public enum IncidentSeverity { LOW, MEDIUM, HIGH, CRITICAL }

	public enum IncidentStatus { REPORTED, UNDER_REVIEW, APPROVED, REJECTED, RESOLVED }

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 40)
	private String incidentCode;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "driver_id", nullable = false)
	private Driver driver;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "assignment_id")
	private AssignmentEntity assignment;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "vehicle_id")
	private Vehicle vehicle;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 40)
	private IncidentType incidentType;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private IncidentSeverity severity;

	@Column(nullable = false)
	private int priorityScore = 50;

	@Column(length = 300)
	private String priorityReason;

	@Column(nullable = false, length = 1000)
	private String description;

	@Column(length = 255)
	private String location;

	@Column(nullable = false)
	private LocalDateTime incidentTime = LocalDateTime.now();

	@Column(length = 255)
	private String attachmentName;

	@Column(length = 500)
	private String attachmentRef;

	@Column(length = 500)
	private String remarks;

	@Column(nullable = false)
	private boolean blocksDelivery = false;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private IncidentStatus status = IncidentStatus.REPORTED;

	@Column(length = 1000)
	private String adminRemarks;

	@Column(length = 100)
	private String reviewedByUsername;

	@Column
	private LocalDateTime reviewedAt;

	@Column
	private LocalDateTime resolvedAt;

	@Column(length = 1000)
	private String resolutionNotes;

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();

	@Column
	private LocalDateTime updatedAt = LocalDateTime.now();

	@PreUpdate
	public void preUpdate() { this.updatedAt = LocalDateTime.now(); }

	public Long getId() { return id; }
	public String getIncidentCode() { return incidentCode; }
	public void setIncidentCode(String incidentCode) { this.incidentCode = incidentCode; }
	public Driver getDriver() { return driver; }
	public void setDriver(Driver driver) { this.driver = driver; }
	public AssignmentEntity getAssignment() { return assignment; }
	public void setAssignment(AssignmentEntity assignment) { this.assignment = assignment; }
	public Vehicle getVehicle() { return vehicle; }
	public void setVehicle(Vehicle vehicle) { this.vehicle = vehicle; }
	public IncidentType getIncidentType() { return incidentType; }
	public void setIncidentType(IncidentType incidentType) { this.incidentType = incidentType; }
	public IncidentSeverity getSeverity() { return severity; }
	public void setSeverity(IncidentSeverity severity) { this.severity = severity; }
	public int getPriorityScore() { return priorityScore; }
	public void setPriorityScore(int priorityScore) { this.priorityScore = priorityScore; }
	public String getPriorityReason() { return priorityReason; }
	public void setPriorityReason(String priorityReason) { this.priorityReason = priorityReason; }
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public String getLocation() { return location; }
	public void setLocation(String location) { this.location = location; }
	public LocalDateTime getIncidentTime() { return incidentTime; }
	public void setIncidentTime(LocalDateTime incidentTime) { this.incidentTime = incidentTime; }
	public String getAttachmentName() { return attachmentName; }
	public void setAttachmentName(String attachmentName) { this.attachmentName = attachmentName; }
	public String getAttachmentRef() { return attachmentRef; }
	public void setAttachmentRef(String attachmentRef) { this.attachmentRef = attachmentRef; }
	public String getRemarks() { return remarks; }
	public void setRemarks(String remarks) { this.remarks = remarks; }
	public boolean isBlocksDelivery() { return blocksDelivery; }
	public void setBlocksDelivery(boolean blocksDelivery) { this.blocksDelivery = blocksDelivery; }
	public IncidentStatus getStatus() { return status; }
	public void setStatus(IncidentStatus status) { this.status = status; }
	public String getAdminRemarks() { return adminRemarks; }
	public void setAdminRemarks(String adminRemarks) { this.adminRemarks = adminRemarks; }
	public String getReviewedByUsername() { return reviewedByUsername; }
	public void setReviewedByUsername(String reviewedByUsername) { this.reviewedByUsername = reviewedByUsername; }
	public LocalDateTime getReviewedAt() { return reviewedAt; }
	public void setReviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; }
	public LocalDateTime getResolvedAt() { return resolvedAt; }
	public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
	public String getResolutionNotes() { return resolutionNotes; }
	public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }
	public LocalDateTime getCreatedAt() { return createdAt; }
	public LocalDateTime getUpdatedAt() { return updatedAt; }
}
