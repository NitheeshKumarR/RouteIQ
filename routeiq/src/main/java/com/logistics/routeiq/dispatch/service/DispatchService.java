package com.logistics.routeiq.dispatch.service;

import com.logistics.routeiq.dispatch.model.*;
import java.util.List;

public interface DispatchService {
    DashboardSummary getDashboardSummary();
    List<Cluster> getAllClusters();
    Cluster getClusterById(Long id);
    List<Assignment> getAllAssignments();
    Assignment getAssignmentById(Long id);
    List<Route> getAllRoutes();
    Route getRouteById(Long id);
    RouteOptimizationResult optimizeRoute(Long routeId);
    CapacityCheckResponse checkVehicleCapacity(CapacityCheckRequest request);
}
