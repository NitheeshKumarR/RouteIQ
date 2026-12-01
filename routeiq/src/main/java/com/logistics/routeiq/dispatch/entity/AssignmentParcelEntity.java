package com.logistics.routeiq.dispatch.entity;

import com.logistics.routeiq.parcel.model.Parcel;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "assignment_parcels",
		uniqueConstraints = @UniqueConstraint(name = "uk_asg_parcel", columnNames = {"assignment_id", "parcel_id"}))
public class AssignmentParcelEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "assignment_id", nullable = false)
	private AssignmentEntity assignment;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "parcel_id", nullable = false)
	private Parcel parcel;

	/** True while this assignment currently holds the parcel; false if transferred during disruption recovery. */
	@Column(nullable = false)
	private boolean active = true;

	@Column(nullable = false, updatable = false)
	private LocalDateTime addedAt = LocalDateTime.now();

	protected AssignmentParcelEntity() {}

	public AssignmentParcelEntity(AssignmentEntity assignment, Parcel parcel) {
		this.assignment = assignment;
		this.parcel = parcel;
		this.active = true;
	}

	public Long getId() { return id; }
	public AssignmentEntity getAssignment() { return assignment; }
	public Parcel getParcel() { return parcel; }
	public boolean isActive() { return active; }
	public void setActive(boolean active) { this.active = active; }
	public LocalDateTime getAddedAt() { return addedAt; }
}
