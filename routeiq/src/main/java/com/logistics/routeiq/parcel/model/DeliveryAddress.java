package com.logistics.routeiq.parcel.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Delivery address — owned by Member 2.
 * Can be reused (customer-saved) or parcel-specific snapshot.
 */
@Entity
@Table(name = "delivery_addresses")
public class DeliveryAddress {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** Nullable — links to customer's saved address if customer-reusable */
	@Column
	private Long customerId;

	@Column(length = 100)
	private String recipientName;

	@Column(nullable = false, length = 255)
	private String addressLine1;

	@Column(length = 255)
	private String addressLine2;

	@Column(length = 100)
	private String landmark;

	@Column(nullable = false, length = 100)
	private String city;

	@Column(length = 100)
	private String state;

	@Column(length = 20)
	private String postalCode;

	@Column(nullable = false, length = 100)
	private String country = "India";

	/** Latitude for clustering (Member 3 consumption). Null = unresolved geocoding. */
	@Column
	private Double latitude;

	/** Longitude for clustering (Member 3 consumption). */
	@Column
	private Double longitude;

	/** True when stored as a reusable customer saved address; false for immutable parcel snapshots. */
	@Column(nullable = false)
	private boolean savedAddress = false;

	@Column(length = 60)
	private String label;

	@Column(nullable = false)
	private boolean active = true;

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();

	@Column
	private LocalDateTime updatedAt = LocalDateTime.now();

	public DeliveryAddress() {}

	@PreUpdate
	public void preUpdate() { this.updatedAt = LocalDateTime.now(); }

	// Getters and setters

	public Long getId() { return id; }

	public Long getCustomerId() { return customerId; }
	public void setCustomerId(Long customerId) { this.customerId = customerId; }

	public String getRecipientName() { return recipientName; }
	public void setRecipientName(String recipientName) { this.recipientName = recipientName; }

	public String getAddressLine1() { return addressLine1; }
	public void setAddressLine1(String addressLine1) { this.addressLine1 = addressLine1; }

	public String getAddressLine2() { return addressLine2; }
	public void setAddressLine2(String addressLine2) { this.addressLine2 = addressLine2; }

	public String getLandmark() { return landmark; }
	public void setLandmark(String landmark) { this.landmark = landmark; }

	public String getCity() { return city; }
	public void setCity(String city) { this.city = city; }

	public String getState() { return state; }
	public void setState(String state) { this.state = state; }

	public String getPostalCode() { return postalCode; }
	public void setPostalCode(String postalCode) { this.postalCode = postalCode; }

	public String getCountry() { return country; }
	public void setCountry(String country) { this.country = country; }

	public Double getLatitude() { return latitude; }
	public void setLatitude(Double latitude) { this.latitude = latitude; }

	public Double getLongitude() { return longitude; }
	public void setLongitude(Double longitude) { this.longitude = longitude; }

	public boolean isSavedAddress() { return savedAddress; }
	public void setSavedAddress(boolean savedAddress) { this.savedAddress = savedAddress; }

	public String getLabel() { return label; }
	public void setLabel(String label) { this.label = label; }

	public boolean isActive() { return active; }
	public void setActive(boolean active) { this.active = active; }

	public LocalDateTime getCreatedAt() { return createdAt; }
	public LocalDateTime getUpdatedAt() { return updatedAt; }
}
