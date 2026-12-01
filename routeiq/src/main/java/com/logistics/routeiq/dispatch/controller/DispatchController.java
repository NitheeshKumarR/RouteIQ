package com.logistics.routeiq.dispatch.controller;

import com.logistics.routeiq.dispatch.model.Assignment;
import com.logistics.routeiq.dispatch.model.DashboardSummary;
import com.logistics.routeiq.dispatch.model.Member3Dtos.*;
import com.logistics.routeiq.dispatch.service.DispatchService;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dispatch")
public class DispatchController {

	private final DispatchService dispatchService;

	public DispatchController(DispatchService dispatchService) {
		this.dispatchService = dispatchService;
	}

	@GetMapping("/dashboard")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<DashboardSummary> getDashboardSummary() {
		return ResponseEntity.ok(dispatchService.getDashboardSummary());
	}

	@GetMapping("/analytics")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<DispatchAnalyticsResponse> getDispatchAnalytics() {
		return ResponseEntity.ok(dispatchService.getDispatchAnalytics());
	}

	@GetMapping("/health")
	public ResponseEntity<Map<String, Object>> getHealth() {
		Map<String, Object> response = new HashMap<>();
		response.put("status", "UP");
		response.put("module", "Dispatch & Route Optimization");
		response.put("service", "Dispatch & Route Optimization Service");
		response.put("timestamp", System.currentTimeMillis());
		return ResponseEntity.ok(response);
	}

	@PostMapping("/plan")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<DispatchPlanResponse> generatePlan(
			@RequestBody(required = false) DispatchPlanRequest request,
			Authentication authentication) {
		return ResponseEntity.ok(dispatchService.generateDispatchPlan(request, authentication.getName()));
	}

	@GetMapping("/plan")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<DispatchPlanResponse> getCurrentPlan() {
		return ResponseEntity.ok(new DispatchPlanResponse(
				new ClusterGenerationResult(0, 0, 0, java.util.List.of(), dispatchService.getAllClusters()),
				dispatchService.getAllAssignments(),
				dispatchService.getAllRoutes(),
				"Current persisted dispatch state"));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<Assignment> getDispatchDetails(@PathVariable Long id) {
		Assignment asg = dispatchService.getAssignmentById(id);
		return asg != null ? ResponseEntity.ok(asg) : ResponseEntity.notFound().build();
	}

	@PostMapping("/{id}/confirm")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<Assignment> confirmDispatch(@PathVariable Long id, Authentication authentication) {
		return ResponseEntity.ok(dispatchService.confirmDispatch(id, authentication.getName()));
	}

	@PostMapping("/{id}/cancel")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<Assignment> cancelDispatch(
			@PathVariable Long id,
			@RequestBody(required = false) UpdateAssignmentStatusRequest request,
			Authentication authentication) {
		return ResponseEntity.ok(dispatchService.cancelAssignment(
				id, request != null ? request.reason() : null, authentication.getName()));
	}
}
