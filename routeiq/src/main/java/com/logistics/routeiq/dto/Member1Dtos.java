package com.logistics.routeiq.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class Member1Dtos {
	private Member1Dtos() {}

	public record UpdateProfileRequest(
			@Size(max = 100) String displayName,
			@Size(max = 30) String phoneNumber,
			@Size(max = 255) String address) {}

	public record ChangePasswordRequest(
			@NotBlank String currentPassword,
			@NotBlank @Size(min = 8, max = 128) String newPassword) {}

	public record AdminUpdateUserRequest(
			@Size(max = 100) String displayName,
			@Size(max = 30) String phoneNumber,
			@Size(max = 255) String address) {}

	public record UserStatusRequest(
			@NotBlank String status,
			@Size(max = 500) String reason) {}

	public record UserStatisticsResponse(
			long totalUsers,
			long totalCustomers,
			long totalDrivers,
			long activeAccounts,
			long suspendedAccounts,
			long pendingDrivers,
			long approvedDrivers,
			long rejectedDrivers) {}

	public record DriverResponse(
			Long id,
			Long userId,
			String username,
			String email,
			String displayName,
			String accountStatus,
			String licenseNumber,
			LocalDate licenseExpiryDate,
			boolean licenseExpired,
			String licenseVerificationStatus,
			String licenseDocumentName,
			boolean hasLicenseDocument,
			String phoneNumber,
			String address,
			String emergencyContact,
			String availabilityStatus,
			String approvalStatus,
			String rejectionReason,
			LocalDateTime approvalTimestamp,
			Long approvingAdminId,
			LocalDateTime createdAt,
			LocalDateTime updatedAt) {}

	public record DriverUpdateRequest(
			@Size(max = 100) String licenseNumber,
			LocalDate licenseExpiryDate,
			@Size(max = 30) String phoneNumber,
			@Size(max = 255) String address,
			@Size(max = 255) String emergencyContact) {}

	public record DriverDecisionRequest(
			String reason,
			String verificationStatus) {}

	public record DriverStatisticsResponse(
			long totalDrivers,
			long pendingDrivers,
			long approvedDrivers,
			long rejectedDrivers,
			long suspendedDrivers,
			long availableDrivers,
			long expiredLicenses) {}

	public record VehicleRequest(
			@NotBlank @Size(max = 30) String registrationNumber,
			@NotBlank String vehicleType,
			@Size(max = 100) String brand,
			@Size(max = 100) String model,
			Integer manufacturingYear,
			@Size(max = 50) String colour,
			@Size(max = 30) String fuelType,
			double maxLoadCapacityKg,
			LocalDate insuranceExpiryDate,
			LocalDate fitnessCertificateExpiryDate,
			LocalDate pollutionCertificateExpiryDate) {}

	public record VehicleResponse(
			Long id,
			String registrationNumber,
			String vehicleType,
			String brand,
			String model,
			Integer manufacturingYear,
			String colour,
			String fuelType,
			double maxLoadCapacityKg,
			String status,
			LocalDate insuranceExpiryDate,
			LocalDate fitnessCertificateExpiryDate,
			LocalDate pollutionCertificateExpiryDate,
			boolean hasExpiredDocuments,
			boolean hasExpiringDocuments,
			LocalDateTime createdAt,
			LocalDateTime updatedAt) {}

	public record VehicleStatusRequest(@NotBlank String status) {}

	public record VehicleStatisticsResponse(
			long totalVehicles,
			long availableVehicles,
			long inUseVehicles,
			long maintenanceVehicles,
			long inactiveVehicles,
			long expiringOrExpiredDocuments) {}
}
