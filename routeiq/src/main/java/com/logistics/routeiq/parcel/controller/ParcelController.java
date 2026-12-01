package com.logistics.routeiq.parcel.controller;

import com.logistics.routeiq.parcel.dto.Member2Dtos.*;
import com.logistics.routeiq.parcel.service.ParcelService;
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
@RequestMapping("/api/parcels")
public class ParcelController {

	private final ParcelService parcelService;

	public ParcelController(ParcelService parcelService) {
		this.parcelService = parcelService;
	}

	@PostMapping
	@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
	public ResponseEntity<ParcelDetailResponse> createParcel(
			@Valid @RequestBody CreateParcelRequest request,
			Authentication authentication) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(parcelService.createParcel(request, authentication));
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
	public Page<ParcelSummaryResponse> listParcels(
			@RequestParam(required = false) String status,
			@RequestParam(required = false) String search,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(defaultValue = "createdAt") String sortBy,
			@RequestParam(defaultValue = "desc") String sortDir,
			Authentication authentication) {
		String safeSort = switch (sortBy) {
			case "deliveryDeadline", "trackingNumber", "status", "weightKg", "createdAt" -> sortBy;
			default -> "createdAt";
		};
		Sort sort = "asc".equalsIgnoreCase(sortDir)
				? Sort.by(safeSort).ascending()
				: Sort.by(safeSort).descending();
		PageRequest pageable = PageRequest.of(page, Math.min(size, 100), sort);

		boolean isAdmin = authentication.getAuthorities().stream()
				.anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
		if (isAdmin) {
			return parcelService.listAdminParcels(status, search, pageable);
		}
		Long customerId = parcelService.resolveUserId(authentication.getName());
		return parcelService.listCustomerOrders(customerId, status, search, pageable);
	}

	@GetMapping("/statistics")
	@PreAuthorize("hasRole('ADMIN')")
	public ParcelStatisticsResponse statistics() {
		return parcelService.getAdminStatistics();
	}

	@GetMapping("/{id}")
	public ParcelDetailResponse getParcel(@PathVariable Long id, Authentication authentication) {
		return parcelService.getParcelDetails(id, authentication);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
	public ParcelDetailResponse updateParcel(
			@PathVariable Long id,
			@Valid @RequestBody UpdateParcelRequest request,
			Authentication authentication) {
		return parcelService.updateParcel(id, request, authentication);
	}

	@PatchMapping("/{id}/cancel")
	@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
	public ParcelDetailResponse cancelParcel(
			@PathVariable Long id,
			@RequestBody(required = false) CancelParcelRequest request,
			Authentication authentication) {
		return parcelService.cancelParcel(id, request != null ? request.reason() : null, authentication);
	}

	@GetMapping("/{id}/history")
	public List<TrackingEventDto> getHistory(@PathVariable Long id, Authentication authentication) {
		return parcelService.getHistory(id, authentication);
	}
}
