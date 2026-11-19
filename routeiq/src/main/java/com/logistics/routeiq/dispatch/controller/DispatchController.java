package com.logistics.routeiq.dispatch.controller;

import com.logistics.routeiq.dispatch.model.*;
import com.logistics.routeiq.dispatch.service.DispatchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Dispatch & Route Optimization REST Controller
 * Provides endpoints for:
 *  - /api/dispatch/dashboard : Admin Dashboard metrics & activities
 *  - /api/clusters : Parcel clustering
 *  - /api/assignments : Driver & vehicle capacity checks and assignments
 *  - /api/routes : Route stops, visualization & optimization
 */
@RestController
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class DispatchController {

    private final DispatchService dispatchService;

    public DispatchController(DispatchService dispatchService) {
        this.dispatchService = dispatchService;
    }

    /**
     * Admin Dashboard Overview endpoint matching Admin dashboard.jpg layout
     */
    @GetMapping("/api/dispatch/dashboard")
    public ResponseEntity<DashboardSummary> getDashboardSummary() {
        return ResponseEntity.ok(dispatchService.getDashboardSummary());
    }

    /**
     * Health check endpoint for Dispatch Module
     */
    @GetMapping("/api/dispatch/health")
    public ResponseEntity<Map<String, Object>> getHealth() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("module", "Dispatch & Route Optimization");
        response.put("service", "Dispatch & Route Optimization Service");
        response.put("timestamp", System.currentTimeMillis());
        return ResponseEntity.ok(response);
    }

    /**
     * API Group: /api/clusters
     * Returns parcel clusters for geographic grouping
     */
    @GetMapping("/api/clusters")
    public ResponseEntity<List<Cluster>> getAllClusters() {
        return ResponseEntity.ok(dispatchService.getAllClusters());
    }

    @GetMapping("/api/clusters/{id}")
    public ResponseEntity<Cluster> getClusterById(@PathVariable Long id) {
        Cluster cluster = dispatchService.getClusterById(id);
        if (cluster == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(cluster);
    }

    /**
     * API Group: /api/assignments
     * Returns vehicle capacity and driver assignments
     */
    @GetMapping("/api/assignments")
    public ResponseEntity<List<Assignment>> getAllAssignments() {
        return ResponseEntity.ok(dispatchService.getAllAssignments());
    }

    @GetMapping("/api/assignments/{id}")
    public ResponseEntity<Assignment> getAssignmentById(@PathVariable Long id) {
        Assignment assignment = dispatchService.getAssignmentById(id);
        if (assignment == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(assignment);
    }

    /**
     * Vehicle capacity validation check
     */
    @PostMapping("/api/assignments/capacity-check")
    public ResponseEntity<CapacityCheckResponse> checkCapacity(@RequestBody CapacityCheckRequest request) {
        return ResponseEntity.ok(dispatchService.checkVehicleCapacity(request));
    }

    /**
     * API Group: /api/routes
     * Returns planned & optimized routes with stops for map visualization
     */
    @GetMapping("/api/routes")
    public ResponseEntity<List<Route>> getAllRoutes() {
        return ResponseEntity.ok(dispatchService.getAllRoutes());
    }

    @GetMapping("/api/routes/{id}")
    public ResponseEntity<Route> getRouteById(@PathVariable Long id) {
        Route route = dispatchService.getRouteById(id);
        if (route == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(route);
    }

    /**
     * Triggers route optimization algorithm (2-opt sequence calculation)
     */
    @PostMapping("/api/routes/{id}/optimize")
    public ResponseEntity<RouteOptimizationResult> optimizeRoute(@PathVariable Long id) {
        return ResponseEntity.ok(dispatchService.optimizeRoute(id));
    }
}
