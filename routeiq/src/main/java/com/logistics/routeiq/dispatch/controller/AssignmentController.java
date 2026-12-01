package com.logistics.routeiq.dispatch.controller;

import com.logistics.routeiq.dispatch.model.Assignment;
import com.logistics.routeiq.dispatch.model.CapacityCheckRequest;
import com.logistics.routeiq.dispatch.model.CapacityCheckResponse;
import com.logistics.routeiq.dispatch.model.Member3Dtos.*;
import com.logistics.routeiq.dispatch.service.DispatchService;
import com.logistics.routeiq.parcel.dto.Member2Dtos.ParcelSummaryResponse;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assignments")
public class AssignmentController {

	private final DispatchService dispatchService;

	public AssignmentController(DispatchService dispatchService) {
		this.dispatchService = dispatchService;
	}

	@PostMapping
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<Assignment> createAssignment(
			@RequestBody CreateAssignmentRequest request,
			Authentication authentication) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(dispatchService.createAssignment(request, authentication.getName()));
	}

	@PostMapping("/auto-assign")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<List<Assignment>> autoAssign(Authentication authentication) {
		return ResponseEntity.ok(dispatchService.autoAssignClusters(authentication.getName()));
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('ADMIN', 'DRIVER')")
	public ResponseEntity<List<Assignment>> getAllAssignments(Authentication authentication) {
		boolean isAdmin = authentication.getAuthorities().stream()
				.anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
		return ResponseEntity.ok(isAdmin
				? dispatchService.getAllAssignments()
				: dispatchService.getAssignmentsForDriver(authentication.getName()));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN', 'DRIVER')")
	public ResponseEntity<Assignment> getAssignmentById(@PathVariable Long id, Authentication authentication) {
		Assignment assignment = dispatchService.getAssignmentById(id);
		if (assignment == null) return ResponseEntity.notFound().build();
		boolean isAdmin = authentication.getAuthorities().stream()
				.anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
		if (!isAdmin) {
			List<Assignment> mine = dispatchService.getAssignmentsForDriver(authentication.getName());
			if (mine.stream().noneMatch(a -> a.getId().equals(id))) {
				throw new org.springframework.security.access.AccessDeniedException("Cannot view another driver's assignment");
			}
		}
		return ResponseEntity.ok(assignment);
	}

	@GetMapping("/{id}/parcels")
	@PreAuthorize("hasAnyRole('ADMIN', 'DRIVER')")
	public ResponseEntity<List<ParcelSummaryResponse>> getAssignmentParcels(
			@PathVariable Long id, Authentication authentication) {
		boolean isAdmin = authentication.getAuthorities().stream()
				.anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
		if (!isAdmin) {
			List<Assignment> mine = dispatchService.getAssignmentsForDriver(authentication.getName());
			if (mine.stream().noneMatch(a -> a.getId().equals(id))) {
				throw new org.springframework.security.access.AccessDeniedException("Cannot view another driver's parcels");
			}
		}
		return ResponseEntity.ok(dispatchService.getAssignmentParcels(id));
	}

	@PatchMapping("/{id}/status")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<Assignment> updateStatus(
			@PathVariable Long id,
			@RequestBody UpdateAssignmentStatusRequest request,
			Authentication authentication) {
		return ResponseEntity.ok(dispatchService.updateAssignmentStatus(
				id, request.status(), request.reason(), authentication.getName()));
	}

	@PostMapping("/{id}/cancel")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<Assignment> cancel(
			@PathVariable Long id,
			@RequestBody(required = false) UpdateAssignmentStatusRequest request,
			Authentication authentication) {
		return ResponseEntity.ok(dispatchService.cancelAssignment(
				id, request != null ? request.reason() : null, authentication.getName()));
	}

	@PostMapping("/{id}/reassign")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<Assignment> reassign(
			@PathVariable Long id,
			@RequestBody ReassignAssignmentRequest request,
			Authentication authentication) {
		return ResponseEntity.ok(dispatchService.reassignAssignment(id, request, authentication.getName()));
	}

	@PostMapping("/capacity-check")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<CapacityCheckResponse> checkCapacity(@RequestBody CapacityCheckRequest request) {
		return ResponseEntity.ok(dispatchService.checkVehicleCapacity(request));
	}
}
