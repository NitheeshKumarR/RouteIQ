package com.logistics.routeiq.operations.model;

import com.logistics.routeiq.dispatch.entity.AssignmentEntity;
import com.logistics.routeiq.model.Driver;
import com.logistics.routeiq.parcel.model.Parcel;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "proof_of_delivery", indexes = {
		@Index(name = "idx_pod_parcel", columnList = "parcel_id", unique = true)
})
public class ProofOfDelivery {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "parcel_id", nullable = false, unique = true)
	private Parcel parcel;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "assignment_id")
	private AssignmentEntity assignment;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "driver_id", nullable = false)
	private Driver driver;

	@Column(nullable = false, length = 120)
	private String recipientName;

	@Column(nullable = false)
	private boolean recipientConfirmed = true;

	@Column(length = 1000)
	private String remarks;

	@Column(length = 255)
	private String deliveryLocation;

	@Column(length = 255)
	private String fileName;

	@Column(length = 500)
	private String fileRef;

	@Column(nullable = false)
	private LocalDateTime deliveredAt = LocalDateTime.now();

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();

	public Long getId() { return id; }
	public Parcel getParcel() { return parcel; }
	public void setParcel(Parcel parcel) { this.parcel = parcel; }
	public AssignmentEntity getAssignment() { return assignment; }
	public void setAssignment(AssignmentEntity assignment) { this.assignment = assignment; }
	public Driver getDriver() { return driver; }
	public void setDriver(Driver driver) { this.driver = driver; }
	public String getRecipientName() { return recipientName; }
	public void setRecipientName(String recipientName) { this.recipientName = recipientName; }
	public boolean isRecipientConfirmed() { return recipientConfirmed; }
	public void setRecipientConfirmed(boolean recipientConfirmed) { this.recipientConfirmed = recipientConfirmed; }
	public String getRemarks() { return remarks; }
	public void setRemarks(String remarks) { this.remarks = remarks; }
	public String getDeliveryLocation() { return deliveryLocation; }
	public void setDeliveryLocation(String deliveryLocation) { this.deliveryLocation = deliveryLocation; }
	public String getFileName() { return fileName; }
	public void setFileName(String fileName) { this.fileName = fileName; }
	public String getFileRef() { return fileRef; }
	public void setFileRef(String fileRef) { this.fileRef = fileRef; }
	public LocalDateTime getDeliveredAt() { return deliveredAt; }
	public void setDeliveredAt(LocalDateTime deliveredAt) { this.deliveredAt = deliveredAt; }
	public LocalDateTime getCreatedAt() { return createdAt; }
}
