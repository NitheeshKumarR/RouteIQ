package com.logistics.routeiq.parcel.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Parcel entity — owned by Member 2.
 *
 * Status lifecycle:
 *   CREATED → ASSIGNED → IN_TRANSIT → OUT_FOR_DELIVERY → DELIVERED
 *   Any state → DELAYED, CANCELLED, EXCEPTION
 */
@Entity
@Table(name = "parcels",
	indexes = {
		@Index(name = "idx_parcels_customer_id", columnList = "customer_id"),
		@Index(name = "idx_parcels_tracking_number", columnList = "tracking_number"),
		@Index(name = "idx_parcels_status", columnList = "status")
	})
public class Parcel {

	public enum ParcelStatus {
		CREATED,
		ASSIGNED,
		IN_TRANSIT,
		OUT_FOR_DELIVERY,
		DELIVERED,
		DELAYED,
		CANCELLED,
		EXCEPTION,
		REASSIGNMENT_PENDING,
		REASSIGNED
	}

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 30, updatable = false)
	private String trackingNumber;

	/** FK to users.id — the customer who created this parcel */
	@Column(nullable = false, name = "customer_id")
	private Long customerId;

	@Column(length = 100)
	private String recipientName;

	@Column(length = 30)
	private String recipientPhone;

	@Column(length = 254)
	private String recipientEmail;

	@Column(length = 500)
	private String description;

	@Column(length = 50)
	private String category;

	@Column(nullable = false, precision = 10, scale = 3)
	private BigDecimal weightKg;

	@Column(precision = 8, scale = 2)
	private BigDecimal lengthCm;

	@Column(precision = 8, scale = 2)
	private BigDecimal widthCm;

	@Column(precision = 8, scale = 2)
	private BigDecimal heightCm;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "delivery_address_id", nullable = false)
	private DeliveryAddress deliveryAddress;

	@Column
	private LocalDateTime deliveryDeadline;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private ParcelStatus status = ParcelStatus.CREATED;

	@Column(length = 1000)
	private String deliveryInstructions;

	/** Current assignment ID (from Member 3). Null = unassigned. */
	@Column
	private Long currentAssignmentId;

	/** Current driver ID (from Member 3/4). */
	@Column
	private Long currentDriverId;

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();

	@Column
	private LocalDateTime updatedAt = LocalDateTime.now();

	@Column
	private LocalDateTime cancelledAt;

	@Column(length = 500)
	private String cancellationReason;

	@Column
	private LocalDateTime deliveredAt;

	@Version
	private Long version;

	public Parcel() {}

	@PreUpdate
	public void preUpdate() { this.updatedAt = LocalDateTime.now(); }

	// Getters and setters

	public Long getId() { return id; }

	public String getTrackingNumber() { return trackingNumber; }
	public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }

	public Long getCustomerId() { return customerId; }
	public void setCustomerId(Long customerId) { this.customerId = customerId; }

	public String getRecipientName() { return recipientName; }
	public void setRecipientName(String recipientName) { this.recipientName = recipientName; }

	public String getRecipientPhone() { return recipientPhone; }
	public void setRecipientPhone(String recipientPhone) { this.recipientPhone = recipientPhone; }

	public String getRecipientEmail() { return recipientEmail; }
	public void setRecipientEmail(String recipientEmail) { this.recipientEmail = recipientEmail; }

	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }

	public String getCategory() { return category; }
	public void setCategory(String category) { this.category = category; }

	public BigDecimal getWeightKg() { return weightKg; }
	public void setWeightKg(BigDecimal weightKg) { this.weightKg = weightKg; }

	public BigDecimal getLengthCm() { return lengthCm; }
	public void setLengthCm(BigDecimal lengthCm) { this.lengthCm = lengthCm; }

	public BigDecimal getWidthCm() { return widthCm; }
	public void setWidthCm(BigDecimal widthCm) { this.widthCm = widthCm; }

	public BigDecimal getHeightCm() { return heightCm; }
	public void setHeightCm(BigDecimal heightCm) { this.heightCm = heightCm; }

	public DeliveryAddress getDeliveryAddress() { return deliveryAddress; }
	public void setDeliveryAddress(DeliveryAddress deliveryAddress) { this.deliveryAddress = deliveryAddress; }

	public LocalDateTime getDeliveryDeadline() { return deliveryDeadline; }
	public void setDeliveryDeadline(LocalDateTime deliveryDeadline) { this.deliveryDeadline = deliveryDeadline; }

	public ParcelStatus getStatus() { return status; }
	public void setStatus(ParcelStatus status) { this.status = status; }

	public String getDeliveryInstructions() { return deliveryInstructions; }
	public void setDeliveryInstructions(String deliveryInstructions) { this.deliveryInstructions = deliveryInstructions; }

	public Long getCurrentAssignmentId() { return currentAssignmentId; }
	public void setCurrentAssignmentId(Long currentAssignmentId) { this.currentAssignmentId = currentAssignmentId; }

	public Long getCurrentDriverId() { return currentDriverId; }
	public void setCurrentDriverId(Long currentDriverId) { this.currentDriverId = currentDriverId; }

	public LocalDateTime getCreatedAt() { return createdAt; }
	public LocalDateTime getUpdatedAt() { return updatedAt; }

	public LocalDateTime getCancelledAt() { return cancelledAt; }
	public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }

	public String getCancellationReason() { return cancellationReason; }
	public void setCancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; }

	public LocalDateTime getDeliveredAt() { return deliveredAt; }
	public void setDeliveredAt(LocalDateTime deliveredAt) { this.deliveredAt = deliveredAt; }

	public Long getVersion() { return version; }
}
