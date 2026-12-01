package com.logistics.routeiq.operations.controller;

import com.logistics.routeiq.dispatch.model.Member3Dtos.ReplacementRecommendationResponse;
import com.logistics.routeiq.operations.dto.Member4Dtos.*;
import com.logistics.routeiq.operations.service.ReassignmentService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reassignments")
public class ReassignmentController {

	private final ReassignmentService reassignmentService;

	public ReassignmentController(ReassignmentService reassignmentService) {
		this.reassignmentService = reassignmentService;
	}

	@GetMapping("/recommendations/{incidentId}")
	@PreAuthorize("hasRole('ADMIN')")
	public ReplacementRecommendationResponse recommendations(
			@PathVariable Long incidentId,
			@RequestParam(required = false) List<Long> affectedParcelIds) {
		return reassignmentService.getRecommendationsForIncident(incidentId, affectedParcelIds);
	}

	@PostMapping
	@PreAuthorize("hasAnyRole('DRIVER', 'ADMIN') and @driverGuard.isApprovedActiveOrAdmin(authentication)")
	public ResponseEntity<ReassignmentRequestDto> create(
			@Valid @RequestBody CreateReassignmentRequestDto request,
			Authentication authentication) {
		boolean isAdmin = authentication.getAuthorities().stream()
				.anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(reassignmentService.createRequest(request, authentication.getName(), isAdmin));
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('DRIVER', 'ADMIN') and @driverGuard.isApprovedActiveOrAdmin(authentication)")
	public List<ReassignmentRequestDto> list(
			@RequestParam(required = false) String status,
			Authentication authentication) {
		boolean isAdmin = authentication.getAuthorities().stream()
				.anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
		return isAdmin
				? reassignmentService.listAll(status)
				: reassignmentService.listForDriver(authentication.getName());
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('DRIVER', 'ADMIN') and @driverGuard.isApprovedActiveOrAdmin(authentication)")
	public ReassignmentRequestDto get(@PathVariable Long id, Authentication authentication) {
		boolean isAdmin = authentication.getAuthorities().stream()
				.anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
		return reassignmentService.getById(id, authentication.getName(), isAdmin);
	}

	@PostMapping("/{id}/approve")
	@PreAuthorize("hasRole('ADMIN')")
	public ReassignmentRequestDto approve(
			@PathVariable Long id,
			@RequestBody(required = false) ApproveReassignmentDto request,
			Authentication authentication) {
		return reassignmentService.approveRequest(id, request, authentication.getName());
	}

	@PostMapping("/{id}/reject")
	@PreAuthorize("hasRole('ADMIN')")
	public ReassignmentRequestDto reject(
			@PathVariable Long id,
			@Valid @RequestBody RejectReassignmentDto request,
			Authentication authentication) {
		return reassignmentService.rejectRequest(id, request, authentication.getName());
	}
}
