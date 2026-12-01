package com.logistics.routeiq.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Driver profile linked 1-to-1 with a User account.
 * Approval workflow: PENDING → APPROVED / REJECTED; can be SUSPENDED.
 */
@Entity
@Table(name = "drivers")
public class Driver {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(optional = false)
	@JoinColumn(name = "user_id", nullable = false, unique = true)
	private User user;

	@Column(length = 100)
	private String licenseNumber;

	@Column
	private LocalDate licenseExpiryDate;

	/**
	 * Licence verification state.
	 * Values: PENDING, VERIFIED, EXPIRED, REJECTED
	 */
	@Column(nullable = false, length = 20)
	private String licenseVerificationStatus = "PENDING";

	@Column(length = 255)
	private String licenseDocumentName;

	@Column(length = 500)
	private String licenseDocumentRef;

	@Column
	private LocalDateTime licenseDocumentUploadedAt;

	@Column(length = 30)
	private String phoneNumber;

	@Column(length = 255)
	private String address;

	@Column(length = 255)
	private String emergencyContact;

	/**
	 * Operational availability for assignment scheduling.
	 * Values: AVAILABLE, BUSY, UNAVAILABLE, OFFLINE
	 */
	@Column(nullable = false, length = 20)
	private String status = "UNAVAILABLE";

	/**
	 * Admin approval state.
	 * Values: PENDING, APPROVED, REJECTED, SUSPENDED
	 */
	@Column(nullable = false, length = 20)
	private String approvalStatus = "PENDING";

	@Column(length = 1000)
	private String rejectionReason;

	@Column
	private LocalDateTime approvalTimestamp;

	@Column
	private Long approvingAdminId;

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();

	@Column
	private LocalDateTime updatedAt = LocalDateTime.now();

	public Driver() {
	}

	public Driver(User user) {
		this.user = user;
	}

	@PreUpdate
	public void preUpdate() {
		this.updatedAt = LocalDateTime.now();
	}

	// Getters and setters

	public Long getId() { return id; }

	public User getUser() { return user; }
	public void setUser(User user) { this.user = user; }

	public String getLicenseNumber() { return licenseNumber; }
	public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }

	public LocalDate getLicenseExpiryDate() { return licenseExpiryDate; }
	public void setLicenseExpiryDate(LocalDate licenseExpiryDate) { this.licenseExpiryDate = licenseExpiryDate; }

	public String getLicenseVerificationStatus() { return licenseVerificationStatus; }
	public void setLicenseVerificationStatus(String licenseVerificationStatus) { this.licenseVerificationStatus = licenseVerificationStatus; }

	public String getLicenseDocumentName() { return licenseDocumentName; }
	public void setLicenseDocumentName(String licenseDocumentName) { this.licenseDocumentName = licenseDocumentName; }

	public String getLicenseDocumentRef() { return licenseDocumentRef; }
	public void setLicenseDocumentRef(String licenseDocumentRef) { this.licenseDocumentRef = licenseDocumentRef; }

	public LocalDateTime getLicenseDocumentUploadedAt() { return licenseDocumentUploadedAt; }
	public void setLicenseDocumentUploadedAt(LocalDateTime licenseDocumentUploadedAt) { this.licenseDocumentUploadedAt = licenseDocumentUploadedAt; }

	public String getPhoneNumber() { return phoneNumber; }
	public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

	public String getAddress() { return address; }
	public void setAddress(String address) { this.address = address; }

	public String getEmergencyContact() { return emergencyContact; }
	public void setEmergencyContact(String emergencyContact) { this.emergencyContact = emergencyContact; }

	public String getStatus() { return status; }
	public void setStatus(String status) { this.status = status; }

	public String getApprovalStatus() { return approvalStatus; }
	public void setApprovalStatus(String approvalStatus) { this.approvalStatus = approvalStatus; }

	public String getRejectionReason() { return rejectionReason; }
	public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }

	public LocalDateTime getApprovalTimestamp() { return approvalTimestamp; }
	public void setApprovalTimestamp(LocalDateTime approvalTimestamp) { this.approvalTimestamp = approvalTimestamp; }

	public Long getApprovingAdminId() { return approvingAdminId; }
	public void setApprovingAdminId(Long approvingAdminId) { this.approvingAdminId = approvingAdminId; }

	public LocalDateTime getCreatedAt() { return createdAt; }
	public LocalDateTime getUpdatedAt() { return updatedAt; }

	public boolean isApproved() { return "APPROVED".equals(approvalStatus); }
	public boolean isPending() { return "PENDING".equals(approvalStatus); }
}
