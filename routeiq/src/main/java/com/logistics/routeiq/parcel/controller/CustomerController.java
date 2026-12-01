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
@RequestMapping("/api/customer")
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
public class CustomerController {

	private final ParcelService parcelService;

	public CustomerController(ParcelService parcelService) {
		this.parcelService = parcelService;
	}

	@GetMapping("/dashboard")
	public CustomerDashboardResponse dashboard(Authentication authentication) {
		Long customerId = parcelService.resolveUserId(authentication.getName());
		return parcelService.getCustomerDashboard(customerId);
	}

	@GetMapping("/orders")
	public Page<ParcelSummaryResponse> orders(
			@RequestParam(required = false) String status,
			@RequestParam(required = false) String search,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size,
			@RequestParam(defaultValue = "createdAt") String sortBy,
			@RequestParam(defaultValue = "desc") String sortDir,
			Authentication authentication) {
		Long customerId = parcelService.resolveUserId(authentication.getName());
		String safeSort = switch (sortBy) {
			case "deliveryDeadline", "trackingNumber", "status", "createdAt" -> sortBy;
			default -> "createdAt";
		};
		Sort sort = "asc".equalsIgnoreCase(sortDir)
				? Sort.by(safeSort).ascending()
				: Sort.by(safeSort).descending();
		return parcelService.listCustomerOrders(
				customerId, status, search, PageRequest.of(page, Math.min(size, 100), sort));
	}

	@GetMapping("/orders/{id}")
	public ParcelDetailResponse orderDetails(@PathVariable Long id, Authentication authentication) {
		return parcelService.getParcelDetails(id, authentication);
	}

	@GetMapping("/analytics")
	public CustomerAnalyticsResponse analytics(
			@RequestParam(defaultValue = "30") int days,
			Authentication authentication) {
		Long customerId = parcelService.resolveUserId(authentication.getName());
		return parcelService.getCustomerAnalytics(customerId, days);
	}

	@GetMapping("/addresses")
	public List<AddressResponse> listAddresses(Authentication authentication) {
		Long customerId = parcelService.resolveUserId(authentication.getName());
		return parcelService.listSavedAddresses(customerId);
	}

	@PostMapping("/addresses")
	public ResponseEntity<AddressResponse> createAddress(
			@Valid @RequestBody AddressRequest request,
			Authentication authentication) {
		Long customerId = parcelService.resolveUserId(authentication.getName());
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(parcelService.createSavedAddress(customerId, request));
	}

	@PutMapping("/addresses/{id}")
	public AddressResponse updateAddress(
			@PathVariable Long id,
			@Valid @RequestBody AddressRequest request,
			Authentication authentication) {
		Long customerId = parcelService.resolveUserId(authentication.getName());
		return parcelService.updateSavedAddress(customerId, id, request);
	}

	@DeleteMapping("/addresses/{id}")
	public ResponseEntity<Void> deleteAddress(
			@PathVariable Long id,
			Authentication authentication) {
		Long customerId = parcelService.resolveUserId(authentication.getName());
		parcelService.deleteSavedAddress(customerId, id);
		return ResponseEntity.noContent().build();
	}
}
