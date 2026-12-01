package com.logistics.routeiq.parcel.controller;

import com.logistics.routeiq.parcel.dto.Member2Dtos.*;
import com.logistics.routeiq.parcel.service.ParcelTrackingService;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tracking")
public class TrackingController {

	private final ParcelTrackingService trackingService;

	public TrackingController(ParcelTrackingService trackingService) {
		this.trackingService = trackingService;
	}

	@GetMapping("/{trackingNumber}")
	public PublicTrackingResponse trackParcel(@PathVariable String trackingNumber) {
		return trackingService.getPublicTracking(trackingNumber);
	}

	@GetMapping("/{trackingNumber}/history")
	public List<TrackingEventDto> getDetailedHistory(
			@PathVariable String trackingNumber,
			Authentication authentication) {
		return trackingService.getAuthorizedHistory(trackingNumber, authentication);
	}

	@GetMapping("/{trackingNumber}/status")
	public Map<String, String> getLatestStatus(@PathVariable String trackingNumber) {
		return Map.of(
				"trackingNumber", trackingNumber.trim().toUpperCase(),
				"status", trackingService.getLatestStatus(trackingNumber).name());
	}
}
