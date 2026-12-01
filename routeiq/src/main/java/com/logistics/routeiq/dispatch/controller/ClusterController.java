package com.logistics.routeiq.dispatch.controller;

import com.logistics.routeiq.dispatch.model.Cluster;
import com.logistics.routeiq.dispatch.model.Member3Dtos.*;
import com.logistics.routeiq.dispatch.service.DispatchService;
import com.logistics.routeiq.parcel.dto.Member2Dtos.ParcelSummaryResponse;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/clusters")
@PreAuthorize("hasRole('ADMIN')")
public class ClusterController {

	private final DispatchService dispatchService;

	public ClusterController(DispatchService dispatchService) {
		this.dispatchService = dispatchService;
	}

	@PostMapping("/generate")
	public ResponseEntity<ClusterGenerationResult> generate(
			@RequestParam(required = false) Double epsKm,
			@RequestParam(required = false) Integer minPts,
			Authentication authentication) {
		return ResponseEntity.ok(dispatchService.generateClusters(epsKm, minPts, authentication.getName()));
	}

	@GetMapping
	public ResponseEntity<List<Cluster>> getAllClusters() {
		return ResponseEntity.ok(dispatchService.getAllClusters());
	}

	@GetMapping("/{id}")
	public ResponseEntity<Cluster> getClusterById(@PathVariable Long id) {
		Cluster cluster = dispatchService.getClusterById(id);
		return cluster != null ? ResponseEntity.ok(cluster) : ResponseEntity.notFound().build();
	}

	@GetMapping("/{id}/parcels")
	public ResponseEntity<List<ParcelSummaryResponse>> getClusterParcels(@PathVariable Long id) {
		return ResponseEntity.ok(dispatchService.getClusterParcels(id));
	}

	@GetMapping("/{id}/vehicles")
	public ResponseEntity<List<VehicleFitDto>> getSuitableVehicles(@PathVariable Long id) {
		return ResponseEntity.ok(dispatchService.getSuitableVehiclesForCluster(id));
	}

	@GetMapping("/{id}/drivers")
	public ResponseEntity<List<EligibleDriverDto>> getEligibleDrivers(@PathVariable Long id) {
		return ResponseEntity.ok(dispatchService.getEligibleDriversForCluster(id));
	}

	@GetMapping("/{id}/capacity")
	public ResponseEntity<ClusterCapacityResponse> getClusterCapacity(@PathVariable Long id) {
		return ResponseEntity.ok(dispatchService.getClusterCapacity(id));
	}

	@PatchMapping("/{id}/status")
	public ResponseEntity<Cluster> updateStatus(
			@PathVariable Long id,
			@RequestBody ClusterStatusPatchRequest request,
			Authentication authentication) {
		return ResponseEntity.ok(dispatchService.updateClusterStatus(id, request.status(), authentication.getName()));
	}
}
