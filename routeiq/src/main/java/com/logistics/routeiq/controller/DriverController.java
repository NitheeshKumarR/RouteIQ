package com.logistics.routeiq.controller;

import com.logistics.routeiq.dto.Member1Dtos.*;
import com.logistics.routeiq.service.DriverService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/drivers")
public class DriverController {

	private final DriverService driverService;

	public DriverController(DriverService driverService) {
		this.driverService = driverService;
	}

	@GetMapping("/me")
	@PreAuthorize("hasAnyRole('DRIVER', 'ADMIN')")
	public DriverResponse ownProfile(Authentication authentication) {
		return driverService.getOwnDriverProfile(authentication.getName());
	}

	@PutMapping("/me")
	@PreAuthorize("hasRole('DRIVER')")
	public DriverResponse updateOwnProfile(
			Authentication authentication,
			@Valid @RequestBody DriverUpdateRequest request) {
		return driverService.updateOwnDriverProfile(authentication.getName(), request);
	}

	@PostMapping(value = "/me/document", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@PreAuthorize("hasRole('DRIVER')")
	public DriverResponse uploadLicenseDocument(
			Authentication authentication,
			@RequestParam("file") MultipartFile file) {
		return driverService.uploadLicenseDocument(authentication.getName(), file);
	}

	@GetMapping
	@PreAuthorize("hasRole('ADMIN')")
	public Page<DriverResponse> listDrivers(
			@RequestParam(required = false) String approvalStatus,
			@RequestParam(required = false) String availability,
			@RequestParam(required = false) String search,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return driverService.listDrivers(
				approvalStatus, availability, search,
				PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending()));
	}

	@GetMapping("/pending")
	@PreAuthorize("hasRole('ADMIN')")
	public List<DriverResponse> listPending() {
		return driverService.listPendingDrivers();
	}

	@GetMapping("/statistics")
	@PreAuthorize("hasRole('ADMIN')")
	public DriverStatisticsResponse statistics() {
		return driverService.getStatistics();
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public DriverResponse getDriver(@PathVariable Long id) {
		return driverService.getDriverById(id);
	}

	@GetMapping("/{id}/document")
	@PreAuthorize("hasAnyRole('ADMIN', 'DRIVER')")
	public ResponseEntity<Resource> downloadDocument(
			@PathVariable Long id,
			Authentication authentication) throws IOException {
		boolean isAdmin = authentication.getAuthorities().stream()
				.anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
		Path path = driverService.resolveLicenseDocumentPath(id, authentication.getName(), isAdmin);
		Resource resource = new UrlResource(path.toUri());
		if (!resource.exists()) {
			return ResponseEntity.notFound().build();
		}
		String contentType = Files.probeContentType(path);
		if (contentType == null) {
			contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
		}
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(contentType))
				.header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + path.getFileName() + "\"")
				.body(resource);
	}

	@PostMapping("/{id}/approve")
	@PreAuthorize("hasRole('ADMIN')")
	public DriverResponse approve(@PathVariable Long id, Authentication authentication) {
		return driverService.approveDriver(id, authentication.getName());
	}

	@PostMapping("/{id}/reject")
	@PreAuthorize("hasRole('ADMIN')")
	public DriverResponse reject(
			@PathVariable Long id,
			@RequestBody DriverDecisionRequest request,
			Authentication authentication) {
		return driverService.rejectDriver(id, request, authentication.getName());
	}

	@PatchMapping("/{id}/status")
	@PreAuthorize("hasRole('ADMIN')")
	public DriverResponse updateApprovalStatus(
			@PathVariable Long id,
			@RequestBody DriverDecisionRequest request,
			Authentication authentication) {
		return driverService.updateDriverApprovalStatus(
				id, request.verificationStatus(), request.reason(), authentication.getName());
	}
}
