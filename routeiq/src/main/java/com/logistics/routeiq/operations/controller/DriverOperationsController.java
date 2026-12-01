package com.logistics.routeiq.operations.controller;

import com.logistics.routeiq.operations.dto.Member4Dtos.*;
import com.logistics.routeiq.operations.service.DriverOperationsService;
import com.logistics.routeiq.operations.service.ProofOfDeliveryService;
import com.logistics.routeiq.parcel.dto.Member2Dtos.PodSummaryDto;
import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/driver-operations")
public class DriverOperationsController {

	private final DriverOperationsService driverOperationsService;
	private final ProofOfDeliveryService podService;

	public DriverOperationsController(
			DriverOperationsService driverOperationsService,
			ProofOfDeliveryService podService) {
		this.driverOperationsService = driverOperationsService;
		this.podService = podService;
	}

	@GetMapping("/dashboard")
	@PreAuthorize("hasRole('DRIVER') and @driverGuard.isApprovedActiveOrAdmin(authentication)")
	public DriverDashboardResponse dashboard(Authentication authentication) {
		return driverOperationsService.getDashboard(authentication.getName());
	}

	@PatchMapping("/availability")
	@PreAuthorize("hasRole('DRIVER') and @driverGuard.isApprovedActiveOrAdmin(authentication)")
	public Map<String, String> updateAvailability(
			@Valid @RequestBody AvailabilityUpdateRequest request,
			Authentication authentication) {
		return driverOperationsService.updateAvailability(authentication.getName(), request.availabilityStatus());
	}

	@GetMapping("/deliveries")
	@PreAuthorize("hasRole('DRIVER') and @driverGuard.isApprovedActiveOrAdmin(authentication)")
	public List<AssignedDeliveryDto> assignedDeliveries(
			@RequestParam(required = false) String status,
			Authentication authentication) {
		return driverOperationsService.getAssignedDeliveries(authentication.getName(), status);
	}

	@PostMapping(value = "/deliveries/{parcelId}/progress", consumes = MediaType.APPLICATION_JSON_VALUE)
	@PreAuthorize("hasRole('DRIVER') and @driverGuard.isApprovedActiveOrAdmin(authentication)")
	public AssignedDeliveryDto updateProgressJson(
			@PathVariable Long parcelId,
			@Valid @RequestBody DeliveryProgressRequest request,
			Authentication authentication) {
		return driverOperationsService.updateDeliveryProgress(
				parcelId, request.action(), request.reason(), request.location(),
				request.recipientName(), request.recipientConfirmed(), request.remarks(),
				null, authentication.getName());
	}

	@PostMapping(value = "/deliveries/{parcelId}/progress", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@PreAuthorize("hasRole('DRIVER') and @driverGuard.isApprovedActiveOrAdmin(authentication)")
	public AssignedDeliveryDto updateProgressMultipart(
			@PathVariable Long parcelId,
			@RequestParam("action") String action,
			@RequestParam(value = "reason", required = false) String reason,
			@RequestParam(value = "location", required = false) String location,
			@RequestParam(value = "recipientName", required = false) String recipientName,
			@RequestParam(value = "recipientConfirmed", required = false) Boolean recipientConfirmed,
			@RequestParam(value = "remarks", required = false) String remarks,
			@RequestParam(value = "file", required = false) MultipartFile file,
			Authentication authentication) {
		return driverOperationsService.updateDeliveryProgress(
				parcelId, action, reason, location, recipientName, recipientConfirmed, remarks,
				file, authentication.getName());
	}

	@GetMapping("/history")
	@PreAuthorize("hasAnyRole('DRIVER', 'ADMIN') and @driverGuard.isApprovedActiveOrAdmin(authentication)")
	public List<DeliveryEventDto> history(Authentication authentication) {
		boolean isAdmin = authentication.getAuthorities().stream()
				.anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
		return isAdmin
				? driverOperationsService.getAllOperationalEvents()
				: driverOperationsService.getDeliveryHistory(authentication.getName());
	}

	@GetMapping("/performance")
	@PreAuthorize("hasRole('DRIVER') and @driverGuard.isApprovedActiveOrAdmin(authentication)")
	public DriverPerformanceResponse performance(Authentication authentication) {
		return driverOperationsService.getPerformanceInsights(authentication.getName());
	}

	@GetMapping("/parcels/{parcelId}/pod")
	@PreAuthorize("hasAnyRole('ADMIN', 'DRIVER', 'USER')")
	public ResponseEntity<PodSummaryDto> getPod(@PathVariable Long parcelId) {
		return podService.findByParcelId(parcelId)
				.map(ResponseEntity::ok)
				.orElse(ResponseEntity.notFound().build());
	}

	@GetMapping("/parcels/{parcelId}/pod/file")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<Resource> downloadPodFile(
			@PathVariable Long parcelId,
			Authentication authentication) throws IOException {
		Path path = podService.resolveAuthorizedPodFile(parcelId, authentication);
		Resource resource = new UrlResource(path.toUri());
		if (!resource.exists()) return ResponseEntity.notFound().build();
		String contentType = Files.probeContentType(path);
		if (contentType == null) contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(contentType))
				.header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + path.getFileName() + "\"")
				.body(resource);
	}
}
