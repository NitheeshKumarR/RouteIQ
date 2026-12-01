package com.logistics.routeiq.parcel.model;

import com.logistics.routeiq.parcel.model.Parcel.ParcelStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Canonical customer-facing shipment timeline entry — owned by Member 2.
 * Updated atomically by ParcelService, Dispatch/AssignmentService (M3),
 * and DriverOperations/ReassignmentService (M4) via ParcelTrackingService.
 */
@Entity
@Table(name = "parcel_status_history", indexes = {
		@Index(name = "idx_psh_parcel_time", columnList = "parcel_id, eventTime"),
		@Index(name = "idx_psh_idempotency", columnList = "idempotencyKey", unique = true)
})
public class ParcelStatusHistory {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "parcel_id", nullable = false)
	private Parcel parcel;

	@Column(nullable = false, length = 60)
	private String eventType;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private ParcelStatus status;

	@Column(nullable = false, length = 500)
	private String description;

	@Column(nullable = false)
	private LocalDateTime eventTime = LocalDateTime.now();

	@Column(length = 255)
	private String location;

	@Column(nullable = false, length = 50)
	private String sourceModule;

	@Column
	private Long actorId;

	@Column(length = 100)
	private String actorName;

	@Column
	private Long relatedAssignmentId;

	@Column
	private Long relatedDriverId;

	@Column
	private Long relatedIncidentId;

	@Column
	private Long relatedReassignmentId;

	@Column(unique = true, length = 160)
	private String idempotencyKey;

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();

	protected ParcelStatusHistory() {}

	public ParcelStatusHistory(
			Parcel parcel,
			String eventType,
			ParcelStatus status,
			String description,
			String location,
			String sourceModule,
			Long actorId,
			String actorName) {
		this.parcel = parcel;
		this.eventType = eventType;
		this.status = status;
		this.description = description;
		this.location = location;
		this.sourceModule = sourceModule;
		this.actorId = actorId;
		this.actorName = actorName;
	}

	public Long getId() { return id; }
	public Parcel getParcel() { return parcel; }
	public String getEventType() { return eventType; }
	public ParcelStatus getStatus() { return status; }
	public String getDescription() { return description; }
	public LocalDateTime getEventTime() { return eventTime; }
	public void setEventTime(LocalDateTime eventTime) { this.eventTime = eventTime; }
	public String getLocation() { return location; }
	public String getSourceModule() { return sourceModule; }
	public Long getActorId() { return actorId; }
	public String getActorName() { return actorName; }
	public Long getRelatedAssignmentId() { return relatedAssignmentId; }
	public void setRelatedAssignmentId(Long relatedAssignmentId) { this.relatedAssignmentId = relatedAssignmentId; }
	public Long getRelatedDriverId() { return relatedDriverId; }
	public void setRelatedDriverId(Long relatedDriverId) { this.relatedDriverId = relatedDriverId; }
	public Long getRelatedIncidentId() { return relatedIncidentId; }
	public void setRelatedIncidentId(Long relatedIncidentId) { this.relatedIncidentId = relatedIncidentId; }
	public Long getRelatedReassignmentId() { return relatedReassignmentId; }
	public void setRelatedReassignmentId(Long relatedReassignmentId) { this.relatedReassignmentId = relatedReassignmentId; }
	public String getIdempotencyKey() { return idempotencyKey; }
	public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
	public LocalDateTime getCreatedAt() { return createdAt; }
}
