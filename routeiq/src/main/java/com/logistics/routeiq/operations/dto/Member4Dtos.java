package com.logistics.routeiq.operations.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class Member4Dtos {
	private Member4Dtos() {}

	public record AvailabilityUpdateRequest(@NotBlank String availabilityStatus) {}

	public record DeliveryProgressRequest(
			@NotBlank String action, // ROUTE_STARTED, ARRIVED, IN_TRANSIT, DELIVERED, DELIVERY_FAILED, DELIVERY_EXCEPTION
			String reason,
			String location,
			String recipientName,
			Boolean recipientConfirmed,
			String remarks) {}

	public record AssignedDeliveryDto(
			Long parcelId,
			String trackingNumber,
			Long assignmentId,
			String assignmentCode,
			Long routeId,
			Long stopId,
			Integer stopOrder,
			String stopStatus,
			String parcelStatus,
			String recipientName,
			String recipientPhone,
			String addressLine1,
			String city,
			String state,
			String postalCode,
			Double latitude,
			Double longitude,
			BigDecimal weightKg,
			String deliveryInstructions,
			LocalDateTime deliveryDeadline,
			String vehiclePlate,
			String estimatedArrival,
			boolean podSubmitted) {}

	public record DeliveryEventDto(
			Long id,
			Long driverId,
			String driverName,
			Long assignmentId,
			Long parcelId,
			String parcelTrackingNumber,
			String eventType,
			String description,
			String location,
			LocalDateTime eventTime) {}

	public record NotificationDto(
			Long id,
			String title,
			String message,
			String category,
			String severity,
			String relatedEntityType,
			Long relatedEntityId,
			String targetRoute,
			boolean read,
			LocalDateTime createdAt) {}

	public record DriverDashboardResponse(
			Long driverId,
			String driverName,
			String approvalStatus,
			String availabilityStatus,
			String currentVehiclePlate,
			String currentVehicleType,
			Long activeAssignmentId,
			String activeAssignmentCode,
			String activeRouteCode,
			long totalAssignedDeliveries,
			long pendingDeliveries,
			long inProgressDeliveries,
			long completedDeliveries,
			long failedOrExceptionDeliveries,
			long activeIncidentsCount,
			long pendingReassignmentsCount,
			long unreadNotificationsCount,
			List<NotificationDto> recentNotifications,
			List<DeliveryEventDto> recentActivity) {}

	public record DriverPerformanceResponse(
			long totalCompleted,
			long totalFailedOrExceptions,
			long onTimeDeliveries,
			double onTimeRatePercentage,
			long incidentsReported) {}

	public record ReportIncidentRequest(
			@NotBlank String incidentType,
			@NotBlank String severity,
			@NotBlank @Size(max = 1000) String description,
			Long assignmentId,
			Long vehicleId,
			@Size(max = 255) String location,
			LocalDateTime incidentTime,
			@Size(max = 500) String remarks,
			Boolean blocksDelivery) {}

	public record IncidentDto(
			Long id,
			String incidentCode,
			Long driverId,
			String driverName,
			Long assignmentId,
			String assignmentCode,
			Long vehicleId,
			String vehiclePlate,
			String incidentType,
			String severity,
			int priorityScore,
			String priorityReason,
			String description,
			String location,
			LocalDateTime incidentTime,
			String attachmentName,
			boolean hasAttachment,
			String remarks,
			boolean blocksDelivery,
			String status,
			String adminRemarks,
			String reviewedByUsername,
			LocalDateTime reviewedAt,
			LocalDateTime resolvedAt,
			String resolutionNotes,
			LocalDateTime createdAt) {}

	public record IncidentDecisionRequest(
			String adminRemarks,
			String resolutionNotes) {}

	public record CreateReassignmentRequestDto(
			Long incidentId,
			Long originalAssignmentId,
			Long proposedDriverId,
			Long proposedVehicleId,
			Long hostAssignmentId,
			List<Long> affectedParcelIds,
			@NotBlank @Size(max = 1000) String reason) {}

	public record ApproveReassignmentDto(
			Long proposedDriverId,
			Long proposedVehicleId,
			Long hostAssignmentId,
			List<Long> affectedParcelIds,
			String adminRemarks) {}

	public record RejectReassignmentDto(
			@NotBlank(message = "Rejection reason is required") String adminRemarks) {}

	public record ReassignmentRequestDto(
			Long id,
			String requestCode,
			Long incidentId,
			String incidentCode,
			String incidentSeverity,
			String incidentType,
			Long originalAssignmentId,
			String originalAssignmentCode,
			Long originalDriverId,
			String originalDriverName,
			Long originalVehicleId,
			String originalVehiclePlate,
			Long proposedDriverId,
			String proposedDriverName,
			Long proposedVehicleId,
			String proposedVehiclePlate,
			Long hostAssignmentId,
			List<Long> affectedParcelIds,
			String reason,
			String status,
			String adminRemarks,
			String decidedByUsername,
			LocalDateTime decidedAt,
			Long resultingAssignmentId,
			LocalDateTime createdAt) {}

	public record ExceptionInsightsResponse(
			long totalIncidents,
			long openIncidents,
			long criticalOrHighIncidents,
			Map<String, Long> countByType,
			Map<String, Long> countByLocation) {}
}
