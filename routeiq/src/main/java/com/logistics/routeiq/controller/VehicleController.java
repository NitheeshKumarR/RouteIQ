package com.logistics.routeiq.controller;

import com.logistics.routeiq.dto.Member1Dtos.*;
import com.logistics.routeiq.service.VehicleService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/vehicles")
@PreAuthorize("hasRole('ADMIN')")
public class VehicleController {

	private final VehicleService vehicleService;

	public VehicleController(VehicleService vehicleService) {
		this.vehicleService = vehicleService;
	}

	@PostMapping
	public ResponseEntity<VehicleResponse> register(
			@Valid @RequestBody VehicleRequest request,
			Authentication authentication) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(vehicleService.registerVehicle(request, authentication.getName()));
	}

	@GetMapping
	public Page<VehicleResponse> list(
			@RequestParam(required = false) String vehicleType,
			@RequestParam(required = false) String status,
			@RequestParam(required = false) String search,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return vehicleService.listVehicles(
				vehicleType, status, search,
				PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending()));
	}

	@GetMapping("/expiring")
	public List<VehicleResponse> expiringDocuments(@RequestParam(defaultValue = "30") int days) {
		return vehicleService.listExpiringVehicles(days);
	}

	@GetMapping("/statistics")
	public VehicleStatisticsResponse statistics() {
		return vehicleService.getStatistics();
	}

	@GetMapping("/{id}")
	public VehicleResponse get(@PathVariable Long id) {
		return vehicleService.getVehicleById(id);
	}

	@PutMapping("/{id}")
	public VehicleResponse update(
			@PathVariable Long id,
			@Valid @RequestBody VehicleRequest request,
			Authentication authentication) {
		return vehicleService.updateVehicle(id, request, authentication.getName());
	}

	@PatchMapping("/{id}/status")
	public VehicleResponse updateStatus(
			@PathVariable Long id,
			@Valid @RequestBody VehicleStatusRequest request,
			Authentication authentication) {
		return vehicleService.updateVehicleStatus(
				id, vehicleService.parseVehicleStatus(request.status()), authentication.getName());
	}

	@DeleteMapping("/{id}")
	public VehicleResponse deactivate(@PathVariable Long id, Authentication authentication) {
		return vehicleService.deactivateVehicle(id, authentication.getName());
	}
}
