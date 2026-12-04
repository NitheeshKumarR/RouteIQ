package com.logistics.routeiq.parcel.service;

import com.logistics.routeiq.model.User;
import com.logistics.routeiq.parcel.dto.Member2Dtos.*;
import com.logistics.routeiq.parcel.model.DeliveryAddress;
import com.logistics.routeiq.parcel.model.Parcel;
import com.logistics.routeiq.parcel.model.Parcel.ParcelStatus;
import com.logistics.routeiq.parcel.model.ParcelStatusHistory;
import com.logistics.routeiq.parcel.repository.ParcelRepository;
import com.logistics.routeiq.parcel.repository.ParcelStatusHistoryRepository;
import com.logistics.routeiq.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Canonical shipment tracking & status history service — owned by Member 2.
 * All modules (Parcel, Dispatch/M3, DriverOps/M4) record parcel lifecycle events here.
 */
@Service
@Transactional(readOnly = true)
public class ParcelTrackingService {

	private static final Set<ParcelStatus> TERMINAL_STATUSES = Set.of(ParcelStatus.DELIVERED, ParcelStatus.CANCELLED);

	private final ParcelRepository parcelRepository;
	private final ParcelStatusHistoryRepository historyRepository;
	private final UserRepository userRepository;

	public ParcelTrackingService(
			ParcelRepository parcelRepository,
			ParcelStatusHistoryRepository historyRepository,
			UserRepository userRepository) {
		this.parcelRepository = parcelRepository;
		this.historyRepository = historyRepository;
		this.userRepository = userRepository;
	}

	@Transactional
	public ParcelStatusHistory recordEvent(
			Long parcelId,
			String eventType,
			ParcelStatus nextStatus,
			String description,
			String location,
			String sourceModule,
			Long actorId,
			String actorName,
			Long relatedAssignmentId,
			Long relatedDriverId,
			Long relatedIncidentId,
			Long relatedReassignmentId,
			String idempotencyKey) {

		if (idempotencyKey != null && !idempotencyKey.isBlank()
				&& historyRepository.existsByIdempotencyKey(idempotencyKey)) {
			return null;
		}

		Parcel parcel = parcelRepository.findById(parcelId)
				.orElseThrow(() -> new NoSuchElementException("Parcel not found: " + parcelId));

		if (TERMINAL_STATUSES.contains(parcel.getStatus()) && nextStatus != parcel.getStatus()) {
			throw new IllegalStateException(
					"Cannot transition parcel " + parcel.getTrackingNumber() + " from terminal status " + parcel.getStatus());
		}

		parcel.setStatus(nextStatus);
		if (nextStatus == ParcelStatus.DELIVERED && parcel.getDeliveredAt() == null) {
			parcel.setDeliveredAt(LocalDateTime.now());
		}
		parcelRepository.save(parcel);

		ParcelStatusHistory entry = new ParcelStatusHistory(
				parcel,
				eventType,
				nextStatus,
				description,
				location,
				sourceModule,
				actorId,
				actorName);
		entry.setRelatedAssignmentId(relatedAssignmentId);
		entry.setRelatedDriverId(relatedDriverId);
		entry.setRelatedIncidentId(relatedIncidentId);
		entry.setRelatedReassignmentId(relatedReassignmentId);
		if (idempotencyKey != null && !idempotencyKey.isBlank()) {
			entry.setIdempotencyKey(idempotencyKey);
		}
		return historyRepository.save(entry);
	}

	public PublicTrackingResponse getPublicTracking(String trackingNumber) {
		Parcel parcel = findByTrackingNumber(trackingNumber);
		List<ParcelStatusHistory> entries = historyRepository.findByParcelIdOrderByEventTimeAscIdAsc(parcel.getId());
		List<TrackingEventDto> minimizedTimeline = entries.stream()
				.map(h -> new TrackingEventDto(
						h.getId(),
						h.getEventType(),
						h.getStatus().name(),
						h.getDescription(),
						h.getEventTime(),
						parcel.getDeliveryAddress().getCity(),
						h.getSourceModule(),
						null,
						null,
						null,
						null,
						null))
				.toList();

		ParcelStatusHistory latest = entries.isEmpty() ? null : entries.get(entries.size() - 1);
		DeliveryAddress addr = parcel.getDeliveryAddress();

		return new PublicTrackingResponse(
				parcel.getTrackingNumber(),
				parcel.getStatus().name(),
				addr.getCity(),
				addr.getCountry(),
				parcel.getDeliveryDeadline(),
				parcel.getDeliveredAt(),
				latest != null ? latest.getDescription() : "Shipment registered",
				latest != null ? latest.getEventTime() : parcel.getCreatedAt(),
				minimizedTimeline);
	}

	public List<TrackingEventDto> getAuthorizedHistory(String trackingNumber, Authentication authentication) {
		Parcel parcel = findByTrackingNumber(trackingNumber);
		if (authentication == null || !authentication.isAuthenticated()) {
			throw new AccessDeniedException("Authentication required to view detailed parcel history");
		}
		boolean isAdmin = authentication.getAuthorities().stream()
				.anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
		if (!isAdmin) {
			User user = userRepository.findByUsernameIgnoreCase(authentication.getName())
					.orElseThrow(() -> new AccessDeniedException("Unauthorized"));
			boolean isOwner = parcel.getCustomerId().equals(user.getId());
			boolean isDriver = authentication.getAuthorities().stream()
					.anyMatch(a -> "ROLE_DRIVER".equals(a.getAuthority()));
			if (!isOwner && !isDriver) {
				throw new AccessDeniedException("You do not have permission to view this parcel's tracking history");
			}
		}
		return historyRepository.findByParcelIdOrderByEventTimeAscIdAsc(parcel.getId()).stream()
				.map(ParcelTrackingService::toDto)
				.toList();
	}

	public ParcelStatus getLatestStatus(String trackingNumber) {
		return findByTrackingNumber(trackingNumber).getStatus();
	}

	private Parcel findByTrackingNumber(String trackingNumber) {
		if (trackingNumber == null || trackingNumber.isBlank() || trackingNumber.length() > 30) {
			throw new IllegalArgumentException("Invalid tracking number");
		}
		return parcelRepository.findByTrackingNumberIgnoreCase(trackingNumber.trim())
				.orElseThrow(() -> new NoSuchElementException("Tracking number not found: " + trackingNumber.trim()));
	}

	public static TrackingEventDto toDto(ParcelStatusHistory h) {
		return new TrackingEventDto(
				h.getId(),
				h.getEventType(),
				h.getStatus().name(),
				h.getDescription(),
				h.getEventTime(),
				h.getLocation(),
				h.getSourceModule(),
				h.getActorName(),
				h.getRelatedAssignmentId(),
				h.getRelatedDriverId(),
				h.getRelatedIncidentId(),
				h.getRelatedReassignmentId());
	}
}
