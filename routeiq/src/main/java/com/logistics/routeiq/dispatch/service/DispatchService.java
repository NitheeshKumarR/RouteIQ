package com.logistics.routeiq.dispatch.service;

import com.logistics.routeiq.dispatch.model.*;
import com.logistics.routeiq.dispatch.model.Member3Dtos.*;
import com.logistics.routeiq.parcel.dto.Member2Dtos.ParcelSummaryResponse;
import java.util.List;

public interface DispatchService {
	DashboardSummary getDashboardSummary();
	DispatchAnalyticsResponse getDispatchAnalytics();

	// Clustering
	ClusterGenerationResult generateClusters(Double epsKm, Integer minPts, String actorUsername);
	List<Cluster> getAllClusters();
	Cluster getClusterById(Long id);
	List<ParcelSummaryResponse> getClusterParcels(Long clusterId);
	List<VehicleFitDto> getSuitableVehiclesForCluster(Long clusterId);
	List<EligibleDriverDto> getEligibleDriversForCluster(Long clusterId);
	ClusterCapacityResponse getClusterCapacity(Long clusterId);
	Cluster updateClusterStatus(Long clusterId, String status, String actorUsername);

	// Assignments & Capacity
	Assignment createAssignment(CreateAssignmentRequest request, String actorUsername);
	List<Assignment> autoAssignClusters(String actorUsername);
	List<Assignment> getAllAssignments();
	List<Assignment> getAssignmentsForDriver(String driverUsername);
	Assignment getAssignmentById(Long id);
	List<ParcelSummaryResponse> getAssignmentParcels(Long assignmentId);
	Assignment updateAssignmentStatus(Long assignmentId, String nextStatus, String reason, String actorUsername);
	Assignment cancelAssignment(Long assignmentId, String reason, String actorUsername);
	Assignment reassignAssignment(Long assignmentId, ReassignAssignmentRequest request, String actorUsername);
	CapacityCheckResponse checkVehicleCapacity(CapacityCheckRequest request);

	// Routes & Stops
	RouteOptimizationResult optimizeRouteForAssignment(Long assignmentId, String actorUsername);
	RouteOptimizationResult optimizeRoute(Long routeId);
	RouteOptimizationResult reoptimizeRoute(Long routeId, String actorUsername);
	List<Route> getAllRoutes();
	List<Route> getRoutesForDriver(String driverUsername);
	Route getRouteById(Long id);
	List<RouteHistoryDto> getRouteHistory(Long assignmentId);
	List<RouteStop> getRouteStops(Long routeId);
	RouteStop updateRouteStopStatus(Long stopId, String nextStatus, String actorUsername, boolean isAdmin);
	RouteProgressResponse getRouteProgress(Long routeId);

	// Dispatch Planning
	DispatchPlanResponse generateDispatchPlan(DispatchPlanRequest request, String actorUsername);
	Assignment confirmDispatch(Long assignmentId, String actorUsername);

	// Disruption Recovery Support (called by Member 4)
	ReplacementRecommendationResponse recommendReplacements(Long originalAssignmentId, List<Long> affectedParcelIds);
	ReassignmentExecutionResult executeReassignment(
			Long originalAssignmentId,
			List<Long> affectedParcelIds,
			Long targetDriverId,
			Long targetVehicleId,
			Long hostAssignmentId,
			boolean originalVehicleDamaged,
			Long incidentId,
			Long reassignmentRequestId,
			String actorUsername);
}
