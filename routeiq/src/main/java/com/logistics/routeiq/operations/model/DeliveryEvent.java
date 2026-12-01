package com.logistics.routeiq.operations.model;

import com.logistics.routeiq.dispatch.entity.AssignmentEntity;
import com.logistics.routeiq.model.Driver;
import com.logistics.routeiq.parcel.model.Parcel;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "delivery_events", indexes = {
		@Index(name = "idx_de_driver_time", columnList = "driver_id, eventTime"),
		@Index(name = "idx_de_parcel", columnList = "parcel_id")
})
public class DeliveryEvent {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "driver_id", nullable = false)
	private Driver driver;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "assignment_id")
	private AssignmentEntity assignment;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "parcel_id")
	private Parcel parcel;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "incident_id")
	private Incident incident;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "reassignment_request_id")
	private ReassignmentRequest reassignmentRequest;

	@Column(nullable = false, length = 60)
	private String eventType;

	@Column(nullable = false, length = 1000)
	private String description;

	@Column(length = 255)
	private String location;

	@Column(nullable = false)
	private LocalDateTime eventTime = LocalDateTime.now();

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();

	protected DeliveryEvent() {}

	public DeliveryEvent(Driver driver, AssignmentEntity assignment, Parcel parcel,
			String eventType, String description, String location) {
		this.driver = driver;
		this.assignment = assignment;
		this.parcel = parcel;
		this.eventType = eventType;
		this.description = description;
		this.location = location;
	}

	public Long getId() { return id; }
	public Driver getDriver() { return driver; }
	public AssignmentEntity getAssignment() { return assignment; }
	public Parcel getParcel() { return parcel; }
	public Incident getIncident() { return incident; }
	public void setIncident(Incident incident) { this.incident = incident; }
	public ReassignmentRequest getReassignmentRequest() { return reassignmentRequest; }
	public void setReassignmentRequest(ReassignmentRequest reassignmentRequest) { this.reassignmentRequest = reassignmentRequest; }
	public String getEventType() { return eventType; }
	public String getDescription() { return description; }
	public String getLocation() { return location; }
	public LocalDateTime getEventTime() { return eventTime; }
	public LocalDateTime getCreatedAt() { return createdAt; }
}
