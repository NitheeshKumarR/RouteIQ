package com.logistics.routeiq.operations.model;

import com.logistics.routeiq.dispatch.entity.AssignmentEntity;
import com.logistics.routeiq.model.Driver;
import com.logistics.routeiq.model.Vehicle;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "reassignment_requests", indexes = {
		@Index(name = "idx_rr_status", columnList = "status"),
		@Index(name = "idx_rr_incident", columnList = "incident_id")
})
public class ReassignmentRequest {

	public enum RequestStatus { PENDING, APPROVED, REJECTED, CANCELLED }

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 40)
	private String requestCode;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "incident_id", nullable = false)
	private Incident incident;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "original_assignment_id", nullable = false)
	private AssignmentEntity originalAssignment;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "original_driver_id", nullable = false)
	private Driver originalDriver;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "original_vehicle_id", nullable = false)
	private Vehicle originalVehicle;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "proposed_driver_id")
	private Driver proposedDriver;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "proposed_vehicle_id")
	private Vehicle proposedVehicle;

	@Column
	private Long hostAssignmentId;

	@Column(length = 1000)
	private String affectedParcelIdsCsv;

	@Column(nullable = false, length = 1000)
	private String reason;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private RequestStatus status = RequestStatus.PENDING;

	@Column(length = 1000)
	private String adminRemarks;

	@Column(length = 100)
	private String decidedByUsername;

	@Column
	private LocalDateTime decidedAt;

	@Column
	private Long resultingAssignmentId;

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();

	@Column
	private LocalDateTime updatedAt = LocalDateTime.now();

	@Version
	private Long version;

	@PreUpdate
	public void preUpdate() { this.updatedAt = LocalDateTime.now(); }

	public Long getId() { return id; }
	public String getRequestCode() { return requestCode; }
	public void setRequestCode(String requestCode) { this.requestCode = requestCode; }
	public Incident getIncident() { return incident; }
	public void setIncident(Incident incident) { this.incident = incident; }
	public AssignmentEntity getOriginalAssignment() { return originalAssignment; }
	public void setOriginalAssignment(AssignmentEntity originalAssignment) { this.originalAssignment = originalAssignment; }
	public Driver getOriginalDriver() { return originalDriver; }
	public void setOriginalDriver(Driver originalDriver) { this.originalDriver = originalDriver; }
	public Vehicle getOriginalVehicle() { return originalVehicle; }
	public void setOriginalVehicle(Vehicle originalVehicle) { this.originalVehicle = originalVehicle; }
	public Driver getProposedDriver() { return proposedDriver; }
	public void setProposedDriver(Driver proposedDriver) { this.proposedDriver = proposedDriver; }
	public Vehicle getProposedVehicle() { return proposedVehicle; }
	public void setProposedVehicle(Vehicle proposedVehicle) { this.proposedVehicle = proposedVehicle; }
	public Long getHostAssignmentId() { return hostAssignmentId; }
	public void setHostAssignmentId(Long hostAssignmentId) { this.hostAssignmentId = hostAssignmentId; }
	public String getAffectedParcelIdsCsv() { return affectedParcelIdsCsv; }
	public void setAffectedParcelIdsCsv(String affectedParcelIdsCsv) { this.affectedParcelIdsCsv = affectedParcelIdsCsv; }
	public String getReason() { return reason; }
	public void setReason(String reason) { this.reason = reason; }
	public RequestStatus getStatus() { return status; }
	public void setStatus(RequestStatus status) { this.status = status; }
	public String getAdminRemarks() { return adminRemarks; }
	public void setAdminRemarks(String adminRemarks) { this.adminRemarks = adminRemarks; }
	public String getDecidedByUsername() { return decidedByUsername; }
	public void setDecidedByUsername(String decidedByUsername) { this.decidedByUsername = decidedByUsername; }
	public LocalDateTime getDecidedAt() { return decidedAt; }
	public void setDecidedAt(LocalDateTime decidedAt) { this.decidedAt = decidedAt; }
	public Long getResultingAssignmentId() { return resultingAssignmentId; }
	public void setResultingAssignmentId(Long resultingAssignmentId) { this.resultingAssignmentId = resultingAssignmentId; }
	public LocalDateTime getCreatedAt() { return createdAt; }
	public LocalDateTime getUpdatedAt() { return updatedAt; }
	public Long getVersion() { return version; }
}
