package com.logistics.routeiq.parcel.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class Member2Dtos {
	private Member2Dtos() {}

	public record AddressRequest(
			@Size(max = 60) String label,
			@Size(max = 100) String recipientName,
			@NotBlank(message = "Address line 1 is required") @Size(max = 255) String addressLine1,
			@Size(max = 255) String addressLine2,
			@Size(max = 100) String landmark,
			@NotBlank(message = "City is required") @Size(max = 100) String city,
			@Size(max = 100) String state,
			@NotBlank(message = "Postal code is required") @Size(min = 4, max = 20) String postalCode,
			@Size(max = 100) String country,
			Double latitude,
			Double longitude) {}

	public record AddressResponse(
			Long id,
			String label,
			String recipientName,
			String addressLine1,
			String addressLine2,
			String landmark,
			String city,
			String state,
			String postalCode,
			String country,
			Double latitude,
			Double longitude,
			boolean missingCoordinates) {}

	public record CreateParcelRequest(
			@NotBlank(message = "Recipient name is required") @Size(max = 100) String recipientName,
			@NotBlank(message = "Recipient phone is required")
			@Pattern(regexp = "^[+0-9()\\-\\s]{7,20}$", message = "Invalid phone number format")
			String recipientPhone,
			@Email(message = "Invalid recipient email") @Size(max = 254) String recipientEmail,
			@NotBlank(message = "Parcel description is required") @Size(max = 500) String description,
			@Size(max = 50) String category,
			@NotNull(message = "Weight is required")
			@DecimalMin(value = "0.01", message = "Weight must be greater than zero")
			@DecimalMax(value = "5000.0", message = "Weight exceeds single-parcel maximum")
			BigDecimal weightKg,
			@DecimalMin(value = "0.0") BigDecimal lengthCm,
			@DecimalMin(value = "0.0") BigDecimal widthCm,
			@DecimalMin(value = "0.0") BigDecimal heightCm,
			@Size(max = 1000) String deliveryInstructions,
			@NotNull(message = "Delivery deadline is required") LocalDateTime deliveryDeadline,
			Long savedAddressId,
			@Valid AddressRequest deliveryAddress,
			Long customerId) {}

	public record UpdateParcelRequest(
			@Size(max = 100) String recipientName,
			@Pattern(regexp = "^[+0-9()\\-\\s]{7,20}$", message = "Invalid phone number format") String recipientPhone,
			@Email @Size(max = 254) String recipientEmail,
			@Size(max = 500) String description,
			@Size(max = 50) String category,
			@DecimalMin(value = "0.01", message = "Weight must be greater than zero") BigDecimal weightKg,
			@Size(max = 1000) String deliveryInstructions,
			LocalDateTime deliveryDeadline,
			@Valid AddressRequest deliveryAddress) {}

	public record CancelParcelRequest(@Size(max = 500) String reason) {}

	public record TrackingEventDto(
			Long id,
			String eventType,
			String status,
			String description,
			LocalDateTime eventTime,
			String location,
			String sourceModule,
			String actorName,
			Long relatedAssignmentId,
			Long relatedDriverId,
			Long relatedIncidentId,
			Long relatedReassignmentId) {}

	public record PodSummaryDto(
			Long id,
			String recipientName,
			boolean recipientConfirmed,
			String remarks,
			String deliveryLocation,
			boolean hasSignatureOrPhoto,
			String fileReferenceUrl,
			LocalDateTime deliveredAt,
			String driverName) {}

	public record ParcelSummaryResponse(
			Long id,
			String trackingNumber,
			Long customerId,
			String customerName,
			String recipientName,
			String destinationCity,
			String destinationState,
			BigDecimal weightKg,
			String status,
			String deadlineStatus,
			LocalDateTime deliveryDeadline,
			Long currentAssignmentId,
			Long currentDriverId,
			String currentDriverName,
			boolean missingCoordinates,
			LocalDateTime createdAt,
			LocalDateTime updatedAt) {}

	public record ParcelDetailResponse(
			Long id,
			String trackingNumber,
			Long customerId,
			String customerName,
			String recipientName,
			String recipientPhone,
			String recipientEmail,
			String description,
			String category,
			BigDecimal weightKg,
			BigDecimal lengthCm,
			BigDecimal widthCm,
			BigDecimal heightCm,
			String deliveryInstructions,
			LocalDateTime deliveryDeadline,
			String deadlineStatus,
			String status,
			AddressResponse deliveryAddress,
			Long currentAssignmentId,
			Long currentDriverId,
			String currentDriverName,
			String currentVehiclePlate,
			LocalDateTime createdAt,
			LocalDateTime updatedAt,
			LocalDateTime cancelledAt,
			String cancellationReason,
			LocalDateTime deliveredAt,
			List<TrackingEventDto> history,
			PodSummaryDto proofOfDelivery) {}

	public record PublicTrackingResponse(
			String trackingNumber,
			String currentStatus,
			String destinationCity,
			String destinationCountry,
			LocalDateTime deliveryDeadline,
			LocalDateTime deliveredAt,
			String latestDescription,
			LocalDateTime latestEventTime,
			List<TrackingEventDto> timeline) {}

	public record ParcelStatisticsResponse(
			long totalParcels,
			long pendingParcels,
			long assignedParcels,
			long inTransitParcels,
			long outForDeliveryParcels,
			long deliveredParcels,
			long delayedParcels,
			long exceptionOrReassigningParcels,
			long cancelledParcels,
			long missingCoordinatesParcels) {}

	public record CustomerDashboardResponse(
			long totalOrders,
			long pendingOrders,
			long inTransitOrders,
			long deliveredOrders,
			long delayedOrders,
			long cancelledOrders,
			List<ParcelSummaryResponse> recentOrders,
			List<TrackingEventDto> recentUpdates) {}

	public record CustomerAnalyticsResponse(
			int days,
			long totalOrders,
			long deliveredCount,
			long inTransitCount,
			long delayedCount,
			long cancelledCount,
			double completionPercentage,
			List<StatusCount> statusDistribution,
			List<DailyCount> deliveriesOverTime) {}

	public record StatusCount(String status, long count) {}
	public record DailyCount(String date, long created, long delivered) {}
}
