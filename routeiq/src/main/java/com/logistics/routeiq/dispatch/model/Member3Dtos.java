package com.logistics.routeiq.dispatch.model;

import java.time.LocalDateTime;
import java.util.List;

public final class Member3Dtos {
	private Member3Dtos() {}

	public record ClusterGenerationResult(
			int clustersCreated,
			int parcelsClustered,
			int needsGeocodingCount,
			List<String> needsGeocodingTrackingNumbers,
			List<Cluster> clusters) {}

	public record ClusterCapacityResponse(
			Long clusterId,
			String clusterCode,
			int parcelCount,
			double totalWeightKg,
			List<VehicleFitDto> suitableVehicles) {}

	public record VehicleFitDto(
			Long vehicleId,
			String registrationNumber,
			String vehicleType,
			String brand,
			String model,
			Integer manufacturingYear,
			String fuelType,
			double maxLoadCapacityKg,
			double remainingCapacityKg,
			double utilizationPercentage,
			boolean fitsCluster,
			boolean hasExpiredDocuments) {}

	public record EligibleDriverDto(
			Long driverId,
			String username,
			String displayName,
			String licenseNumber,
			String availabilityStatus,
			boolean busyWithActiveAssignment) {}

	public record CreateAssignmentRequest(
			Long clusterId,
			Long driverId,
			Long vehicleId,
			List<Long> parcelIds) {}

	public record UpdateAssignmentStatusRequest(
			String status,
			String reason) {}

	public record ReassignAssignmentRequest(
			Long newDriverId,
			Long newVehicleId,
			String reason) {}

	public record StopStatusUpdateRequest(
			String status,
			String notes) {}

	public record RouteProgressResponse(
			Long routeId,
			String routeCode,
			int totalStops,
			int completedStops,
			int failedStops,
			int pendingStops,
			double progressPercentage,
			String routeStatus) {}

	public record DispatchPlanRequest(
			Double epsKm,
			Integer minPts,
			boolean autoAssign) {}

	public record DispatchPlanResponse(
			ClusterGenerationResult clustering,
			List<Assignment> assignments,
			List<Route> routes,
			String summaryMessage) {}

	public record DispatchAnalyticsResponse(
			long totalClusters,
			long assignedClusters,
			long pendingAssignments,
			long activeDispatches,
			long completedDispatches,
			long cancelledDispatches,
			long totalRoutesGenerated,
			double averageRouteDistanceKm,
			double averageVehicleUtilizationPercentage) {}

	public record ReplacementCandidateDto(
			String candidateType, // DEDICATED_AVAILABLE or ACTIVE_ROUTE_SPARE_CAPACITY
			Long driverId,
			String driverName,
			String driverAvailability,
			Long vehicleId,
			String vehiclePlate,
			String vehicleType,
			double vehicleMaxCapacityKg,
			double remainingCapacityKg,
			double projectedUtilizationPercentage,
			Long hostAssignmentId,
			String hostAssignmentCode,
			double estimatedDetourKm,
			int score,
			boolean fitsAllRemaining,
			int fitParcelCount,
			String explanation) {}

	public record ReplacementRecommendationResponse(
			Long originalAssignmentId,
			String originalAssignmentCode,
			int remainingParcelCount,
			double remainingWeightKg,
			List<ReplacementCandidateDto> candidates,
			List<Long> unassignableParcelIds,
			String summary) {}

	public record ReassignmentExecutionResult(
			Long newOrHostAssignmentId,
			String assignmentCode,
			Long newDriverId,
			String newDriverName,
			Long newVehicleId,
			String newVehiclePlate,
			Long updatedRouteId,
			List<Long> reassignedParcelIds,
			List<Long> remainingOriginalParcelIds,
			boolean originalAssignmentClosed) {}

	public record ClusterStatusPatchRequest(String status) {}

	public record RouteHistoryDto(
			Long id,
			String routeCode,
			int versionNumber,
			String status,
			double totalDistanceKm,
			double baselineDistanceKm,
			int estimatedDurationMinutes,
			String optimizationAlgorithm,
			String distanceNote,
			LocalDateTime createdAt) {}
}
