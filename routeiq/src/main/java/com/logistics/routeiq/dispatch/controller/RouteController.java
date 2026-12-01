package com.logistics.routeiq.dispatch.controller;

import com.logistics.routeiq.dispatch.model.Member3Dtos.*;
import com.logistics.routeiq.dispatch.model.Route;
import com.logistics.routeiq.dispatch.model.RouteOptimizationResult;
import com.logistics.routeiq.dispatch.model.RouteStop;
import com.logistics.routeiq.dispatch.service.DispatchService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/routes")
public class RouteController {

	private final DispatchService dispatchService;

	public RouteController(DispatchService dispatchService) {
		this.dispatchService = dispatchService;
	}

	@PostMapping("/optimize/{assignmentId}")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<RouteOptimizationResult> optimizeForAssignment(
			@PathVariable Long assignmentId,
			Authentication authentication) {
		return ResponseEntity.ok(dispatchService.optimizeRouteForAssignment(assignmentId, authentication.getName()));
	}

	@PostMapping("/{id}/optimize")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<RouteOptimizationResult> optimizeRoute(@PathVariable Long id) {
		return ResponseEntity.ok(dispatchService.optimizeRoute(id));
	}

	@PostMapping("/{id}/reoptimize")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<RouteOptimizationResult> reoptimizeRoute(
			@PathVariable Long id, Authentication authentication) {
		return ResponseEntity.ok(dispatchService.reoptimizeRoute(id, authentication.getName()));
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('ADMIN', 'DRIVER')")
	public ResponseEntity<List<Route>> getAllRoutes(Authentication authentication) {
		boolean isAdmin = authentication.getAuthorities().stream()
				.anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
		return ResponseEntity.ok(isAdmin
				? dispatchService.getAllRoutes()
				: dispatchService.getRoutesForDriver(authentication.getName()));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN', 'DRIVER')")
	public ResponseEntity<Route> getRouteById(@PathVariable Long id) {
		Route route = dispatchService.getRouteById(id);
		return route != null ? ResponseEntity.ok(route) : ResponseEntity.notFound().build();
	}

	@GetMapping("/{id}/stops")
	@PreAuthorize("hasAnyRole('ADMIN', 'DRIVER')")
	public ResponseEntity<List<RouteStop>> getRouteStops(@PathVariable Long id) {
		return ResponseEntity.ok(dispatchService.getRouteStops(id));
	}

	@GetMapping("/{id}/visualization")
	@PreAuthorize("hasAnyRole('ADMIN', 'DRIVER')")
	public ResponseEntity<Route> getRouteVisualization(@PathVariable Long id) {
		Route route = dispatchService.getRouteById(id);
		return route != null ? ResponseEntity.ok(route) : ResponseEntity.notFound().build();
	}

	@GetMapping("/{id}/progress")
	@PreAuthorize("hasAnyRole('ADMIN', 'DRIVER')")
	public ResponseEntity<RouteProgressResponse> getRouteProgress(@PathVariable Long id) {
		return ResponseEntity.ok(dispatchService.getRouteProgress(id));
	}

	@GetMapping("/assignment/{assignmentId}/history")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<List<RouteHistoryDto>> getRouteHistory(@PathVariable Long assignmentId) {
		return ResponseEntity.ok(dispatchService.getRouteHistory(assignmentId));
	}

	@PatchMapping("/stops/{stopId}/status")
	@PreAuthorize("hasAnyRole('ADMIN', 'DRIVER')")
	public ResponseEntity<RouteStop> updateStopStatus(
			@PathVariable Long stopId,
			@RequestBody StopStatusUpdateRequest request,
			Authentication authentication) {
		boolean isAdmin = authentication.getAuthorities().stream()
				.anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
		return ResponseEntity.ok(dispatchService.updateRouteStopStatus(
				stopId, request.status(), authentication.getName(), isAdmin));
	}
}
