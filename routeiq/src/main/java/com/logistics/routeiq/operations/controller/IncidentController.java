package com.logistics.routeiq.operations.controller;

import com.logistics.routeiq.operations.dto.Member4Dtos.*;
import com.logistics.routeiq.operations.service.IncidentService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

	private final IncidentService incidentService;

	public IncidentController(IncidentService incidentService) {
		this.incidentService = incidentService;
	}

	@PostMapping
	@PreAuthorize("hasRole('DRIVER') and @driverGuard.isApprovedActiveOrAdmin(authentication)")
	public ResponseEntity<IncidentDto> reportIncident(
			@Valid @RequestBody ReportIncidentRequest request,
			Authentication authentication) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(incidentService.reportIncident(request, authentication.getName()));
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('DRIVER', 'ADMIN') and @driverGuard.isApprovedActiveOrAdmin(authentication)")
	public List<IncidentDto> list(
			@RequestParam(required = false) String status,
			@RequestParam(required = false) String severity,
			@RequestParam(required = false) String type,
			Authentication authentication) {
		boolean isAdmin = authentication.getAuthorities().stream()
				.anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
		return isAdmin
				? incidentService.listIncidents(status, severity, type)
				: incidentService.listDriverIncidents(authentication.getName());
	}

	@GetMapping("/insights")
	@PreAuthorize("hasRole('ADMIN')")
	public ExceptionInsightsResponse insights() {
		return incidentService.getExceptionInsights();
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('DRIVER', 'ADMIN') and @driverGuard.isApprovedActiveOrAdmin(authentication)")
	public IncidentDto get(@PathVariable Long id, Authentication authentication) {
		boolean isAdmin = authentication.getAuthorities().stream()
				.anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
		return incidentService.getIncident(id, authentication.getName(), isAdmin);
	}

	@PatchMapping("/{id}/review")
	@PreAuthorize("hasRole('ADMIN')")
	public IncidentDto review(@PathVariable Long id, Authentication authentication) {
		return incidentService.startReview(id, authentication.getName());
	}

	@PostMapping("/{id}/approve")
	@PreAuthorize("hasRole('ADMIN')")
	public IncidentDto approve(
			@PathVariable Long id,
			@RequestBody(required = false) IncidentDecisionRequest request,
			Authentication authentication) {
		return incidentService.approveIncident(id, request, authentication.getName());
	}

	@PostMapping("/{id}/reject")
	@PreAuthorize("hasRole('ADMIN')")
	public IncidentDto reject(
			@PathVariable Long id,
			@RequestBody IncidentDecisionRequest request,
			Authentication authentication) {
		return incidentService.rejectIncident(id, request, authentication.getName());
	}

	@PostMapping("/{id}/resolve")
	@PreAuthorize("hasRole('ADMIN')")
	public IncidentDto resolve(
			@PathVariable Long id,
			@RequestBody(required = false) IncidentDecisionRequest request,
			Authentication authentication) {
		return incidentService.resolveIncident(id, request, authentication.getName());
	}
}
