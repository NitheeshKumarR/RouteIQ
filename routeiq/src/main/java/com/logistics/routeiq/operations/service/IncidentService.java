package com.logistics.routeiq.operations.service;

import com.logistics.routeiq.dispatch.entity.AssignmentEntity;
import com.logistics.routeiq.dispatch.entity.AssignmentParcelEntity;
import com.logistics.routeiq.dispatch.repository.AssignmentParcelRepository;
import com.logistics.routeiq.dispatch.repository.AssignmentRepository;
import com.logistics.routeiq.model.Driver;
import com.logistics.routeiq.model.Vehicle;
import com.logistics.routeiq.operations.dto.Member4Dtos.*;
import com.logistics.routeiq.operations.model.DeliveryEvent;
import com.logistics.routeiq.operations.model.Incident;
import com.logistics.routeiq.operations.model.Incident.IncidentSeverity;
import com.logistics.routeiq.operations.model.Incident.IncidentStatus;
import com.logistics.routeiq.operations.model.Incident.IncidentType;
import com.logistics.routeiq.operations.repository.DeliveryEventRepository;
import com.logistics.routeiq.operations.repository.IncidentRepository;
import com.logistics.routeiq.parcel.model.Parcel;
import com.logistics.routeiq.parcel.model.Parcel.ParcelStatus;
import com.logistics.routeiq.parcel.service.ParcelTrackingService;
import com.logistics.routeiq.repository.VehicleRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class IncidentService {

	private final IncidentRepository incidentRepository;
	private final AssignmentRepository assignmentRepository;
	private final AssignmentParcelRepository assignmentParcelRepository;
	private final VehicleRepository vehicleRepository;
	private final DeliveryEventRepository deliveryEventRepository;
	private final DriverOperationsService driverOperationsService;
	private final NotificationService notificationService;
	private final ParcelTrackingService parcelTrackingService;

	public IncidentService(
			IncidentRepository incidentRepository,
			AssignmentRepository assignmentRepository,
			AssignmentParcelRepository assignmentParcelRepository,
			VehicleRepository vehicleRepository,
			DeliveryEventRepository deliveryEventRepository,
			DriverOperationsService driverOperationsService,
			NotificationService notificationService,
			ParcelTrackingService parcelTrackingService) {
		this.incidentRepository = incidentRepository;
		this.assignmentRepository = assignmentRepository;
		this.assignmentParcelRepository = assignmentParcelRepository;
		this.vehicleRepository = vehicleRepository;
		this.deliveryEventRepository = deliveryEventRepository;
		this.driverOperationsService = driverOperationsService;
		this.notificationService = notificationService;
		this.parcelTrackingService = parcelTrackingService;
	}

	@Transactional
	public IncidentDto reportIncident(ReportIncidentRequest req, String driverUsername) {
		Driver driver = driverOperationsService.requireApprovedActiveDriver(driverUsername);
		IncidentType type = parseType(req.incidentType());
		IncidentSeverity severity = parseSeverity(req.severity());

		AssignmentEntity assignment = null;
		if (req.assignmentId() != null) {
			assignment = assignmentRepository.findById(req.assignmentId())
					.orElseThrow(() -> new NoSuchElementException("Assignment not found: " + req.assignmentId()));
			if (!assignment.getDriver().getId().equals(driver.getId())) {
				throw new AccessDeniedException("Cannot report an incident against another driver's assignment");
			}
		} else {
			assignment = assignmentRepository.findByDriverIdAndStatusIn(
					driver.getId(), List.of("DISPATCHED", "IN_PROGRESS", "ROUTE_GENERATED", "ASSIGNED"))
					.stream().findFirst().orElse(null);
		}

		Vehicle vehicle = null;
		if (req.vehicleId() != null) {
			vehicle = vehicleRepository.findById(req.vehicleId())
					.orElseThrow(() -> new NoSuchElementException("Vehicle not found: " + req.vehicleId()));
		} else if (assignment != null) {
			vehicle = assignment.getVehicle();
		}

		int affectedCount = assignment != null
				? (int) assignmentParcelRepository.findByAssignmentIdAndActiveTrue(assignment.getId()).stream()
						.filter(ap -> ap.getParcel().getStatus() != ParcelStatus.DELIVERED
								&& ap.getParcel().getStatus() != ParcelStatus.CANCELLED)
						.count()
				: 0;

		boolean blocks = req.blocksDelivery() != null
				? req.blocksDelivery()
				: (severity == IncidentSeverity.HIGH || severity == IncidentSeverity.CRITICAL
						|| type == IncidentType.VEHICLE_BREAKDOWN || type == IncidentType.ROAD_ACCIDENT
						|| type == IncidentType.MEDICAL_EMERGENCY);

		int baseScore = switch (severity) {
			case CRITICAL -> 90;
			case HIGH -> 75;
			case MEDIUM -> 50;
			case LOW -> 25;
		};
		int priorityScore = Math.min(100, baseScore + Math.min(10, affectedCount));
		String priorityReason = severity.name() + " severity"
				+ (affectedCount > 0 ? ", " + affectedCount + " undelivered parcel(s) impacted" : "")
				+ (blocks ? ", blocks active delivery" : ", non-blocking");

		Incident incident = new Incident();
		incident.setIncidentCode(String.format("INC-%d-%04d", LocalDate.now().getYear(), incidentRepository.count() + 1));
		incident.setDriver(driver);
		incident.setAssignment(assignment);
		incident.setVehicle(vehicle);
		incident.setIncidentType(type);
		incident.setSeverity(severity);
		incident.setPriorityScore(priorityScore);
		incident.setPriorityReason(priorityReason);
		incident.setDescription(req.description().trim());
		incident.setLocation(req.location() != null && !req.location().isBlank() ? req.location().trim() : null);
		incident.setIncidentTime(req.incidentTime() != null ? req.incidentTime() : LocalDateTime.now());
		incident.setRemarks(req.remarks() != null && !req.remarks().isBlank() ? req.remarks().trim() : null);
		incident.setBlocksDelivery(blocks);
		incident.setStatus(IncidentStatus.REPORTED);

		Incident saved = incidentRepository.save(incident);

		DeliveryEvent event = new DeliveryEvent(driver, assignment, null, "INCIDENT_REPORTED",
				saved.getIncidentCode() + " (" + type.name() + ", " + severity.name() + "): " + saved.getDescription(),
				saved.getLocation());
		event.setIncident(saved);
		deliveryEventRepository.save(event);

		notificationService.notifyAdmins(
				"Disruption Reported: " + saved.getIncidentCode(),
				resolveDriverName(driver) + " reported " + type.name() + " (" + severity.name() + ")"
						+ (saved.getLocation() != null ? " at " + saved.getLocation() : ""),
				"INCIDENT",
				severity == IncidentSeverity.CRITICAL || severity == IncidentSeverity.HIGH ? "CRITICAL" : "WARNING",
				"INCIDENT", saved.getId(), "Reassignment");

		return toDto(saved);
	}

	public List<IncidentDto> listIncidents(String statusStr, String severityStr, String typeStr) {
		IncidentStatus status = statusStr != null && !statusStr.isBlank() && !"ALL".equalsIgnoreCase(statusStr)
				? IncidentStatus.valueOf(statusStr.trim().toUpperCase()) : null;
		IncidentSeverity sev = severityStr != null && !severityStr.isBlank() && !"ALL".equalsIgnoreCase(severityStr)
				? parseSeverity(severityStr) : null;
		IncidentType type = typeStr != null && !typeStr.isBlank() && !"ALL".equalsIgnoreCase(typeStr)
				? parseType(typeStr) : null;
		return incidentRepository.searchIncidents(status, sev, type).stream().map(this::toDto).toList();
	}

	public List<IncidentDto> listDriverIncidents(String driverUsername) {
		Driver driver = driverOperationsService.requireApprovedActiveDriver(driverUsername);
		return incidentRepository.findByDriverIdOrderByCreatedAtDesc(driver.getId()).stream()
				.map(this::toDto).toList();
	}

	public IncidentDto getIncident(Long id, String username, boolean isAdmin) {
		Incident inc = incidentRepository.findById(id)
				.orElseThrow(() -> new NoSuchElementException("Incident not found: " + id));
		if (!isAdmin && !inc.getDriver().getUser().getUsername().equalsIgnoreCase(username)) {
			throw new AccessDeniedException("Cannot view another driver's incident");
		}
		return toDto(inc);
	}

	@Transactional
	public IncidentDto startReview(Long id, String adminUsername) {
		Incident inc = incidentRepository.findById(id)
				.orElseThrow(() -> new NoSuchElementException("Incident not found: " + id));
		if (inc.getStatus() != IncidentStatus.REPORTED) {
			throw new IllegalStateException("Only REPORTED incidents can move to UNDER_REVIEW");
		}
		inc.setStatus(IncidentStatus.UNDER_REVIEW);
		inc.setReviewedByUsername(adminUsername);
		inc.setReviewedAt(LocalDateTime.now());
		return toDto(incidentRepository.save(inc));
	}

	@Transactional
	public IncidentDto approveIncident(Long id, IncidentDecisionRequest req, String adminUsername) {
		Incident inc = incidentRepository.findById(id)
				.orElseThrow(() -> new NoSuchElementException("Incident not found: " + id));
		if (inc.getStatus() != IncidentStatus.REPORTED && inc.getStatus() != IncidentStatus.UNDER_REVIEW) {
			throw new IllegalStateException("Incident cannot be approved in status " + inc.getStatus());
		}
		inc.setStatus(IncidentStatus.APPROVED);
		inc.setReviewedByUsername(adminUsername);
		inc.setReviewedAt(LocalDateTime.now());
		if (req != null && req.adminRemarks() != null) inc.setAdminRemarks(req.adminRemarks().trim());
		Incident saved = incidentRepository.save(inc);

		// If blocking delivery, mark affected undelivered parcels as interrupted/pending reassignment
		if (saved.isBlocksDelivery() && saved.getAssignment() != null) {
			for (AssignmentParcelEntity ap : assignmentParcelRepository.findByAssignmentIdAndActiveTrue(saved.getAssignment().getId())) {
				Parcel p = ap.getParcel();
				if (p.getStatus() != ParcelStatus.DELIVERED && p.getStatus() != ParcelStatus.CANCELLED) {
					parcelTrackingService.recordEvent(
							p.getId(), "DELIVERY_INTERRUPTED", ParcelStatus.REASSIGNMENT_PENDING,
							"Delivery interrupted due to " + saved.getIncidentType().name() + "; reassignment under review",
							saved.getLocation() != null ? saved.getLocation() : p.getDeliveryAddress().getCity(),
							"INCIDENT_MANAGEMENT", 0L, adminUsername,
							saved.getAssignment().getId(), saved.getDriver().getId(), saved.getId(), null,
							"INC-INT-" + saved.getId() + "-P-" + p.getId());
				}
			}
		}

		notificationService.notifyUser(saved.getDriver().getUser().getId(),
				"Incident Approved: " + saved.getIncidentCode(),
				"Admin approved your disruption report" + (saved.getAdminRemarks() != null ? ": " + saved.getAdminRemarks() : "."),
				"INCIDENT", "INFO", "INCIDENT", saved.getId(), "my-incidents");

		return toDto(saved);
	}

	@Transactional
	public IncidentDto rejectIncident(Long id, IncidentDecisionRequest req, String adminUsername) {
		if (req == null || req.adminRemarks() == null || req.adminRemarks().isBlank()) {
			throw new IllegalArgumentException("Rejection reason / admin remarks are mandatory");
		}
		Incident inc = incidentRepository.findById(id)
				.orElseThrow(() -> new NoSuchElementException("Incident not found: " + id));
		if (inc.getStatus() != IncidentStatus.REPORTED && inc.getStatus() != IncidentStatus.UNDER_REVIEW) {
			throw new IllegalStateException("Incident cannot be rejected in status " + inc.getStatus());
		}
		inc.setStatus(IncidentStatus.REJECTED);
		inc.setReviewedByUsername(adminUsername);
		inc.setReviewedAt(LocalDateTime.now());
		inc.setAdminRemarks(req.adminRemarks().trim());
		Incident saved = incidentRepository.save(inc);

		notificationService.notifyUser(saved.getDriver().getUser().getId(),
				"Incident Rejected: " + saved.getIncidentCode(),
				"Admin rejected your incident report: " + saved.getAdminRemarks(),
				"INCIDENT", "WARNING", "INCIDENT", saved.getId(), "my-incidents");

		return toDto(saved);
	}

	@Transactional
	public IncidentDto resolveIncident(Long id, IncidentDecisionRequest req, String adminUsername) {
		Incident inc = incidentRepository.findById(id)
				.orElseThrow(() -> new NoSuchElementException("Incident not found: " + id));
		if (inc.getStatus() != IncidentStatus.APPROVED) {
			throw new IllegalStateException("Only APPROVED incidents can be marked RESOLVED");
		}
		inc.setStatus(IncidentStatus.RESOLVED);
		inc.setResolvedAt(LocalDateTime.now());
		if (req != null && req.resolutionNotes() != null) inc.setResolutionNotes(req.resolutionNotes().trim());
		Incident saved = incidentRepository.save(inc);

		DeliveryEvent event = new DeliveryEvent(saved.getDriver(), saved.getAssignment(), null,
				"INCIDENT_RESOLVED", "Incident " + saved.getIncidentCode() + " marked resolved by " + adminUsername,
				saved.getLocation());
		event.setIncident(saved);
		deliveryEventRepository.save(event);

		notificationService.notifyUser(saved.getDriver().getUser().getId(),
				"Incident Resolved: " + saved.getIncidentCode(),
				"Disruption " + saved.getIncidentCode() + " has been resolved.",
				"INCIDENT", "INFO", "INCIDENT", saved.getId(), "my-incidents");

		return toDto(saved);
	}

	public ExceptionInsightsResponse getExceptionInsights() {
		List<Incident> all = incidentRepository.findAll();
		long open = all.stream().filter(i -> i.getStatus() != IncidentStatus.RESOLVED && i.getStatus() != IncidentStatus.REJECTED).count();
		long critHigh = all.stream().filter(i -> i.getSeverity() == IncidentSeverity.CRITICAL || i.getSeverity() == IncidentSeverity.HIGH).count();
		Map<String, Long> byType = all.stream()
				.collect(Collectors.groupingBy(i -> i.getIncidentType().name(), Collectors.counting()));
		Map<String, Long> byLoc = all.stream()
				.filter(i -> i.getLocation() != null && !i.getLocation().isBlank())
				.collect(Collectors.groupingBy(Incident::getLocation, Collectors.counting()));
		return new ExceptionInsightsResponse(all.size(), open, critHigh, byType, byLoc);
	}

	public IncidentDto toDto(Incident i) {
		return new IncidentDto(
				i.getId(), i.getIncidentCode(),
				i.getDriver().getId(), resolveDriverName(i.getDriver()),
				i.getAssignment() != null ? i.getAssignment().getId() : null,
				i.getAssignment() != null ? i.getAssignment().getAssignmentCode() : null,
				i.getVehicle() != null ? i.getVehicle().getId() : null,
				i.getVehicle() != null ? i.getVehicle().getRegistrationNumber() : null,
				i.getIncidentType().name(), i.getSeverity().name(),
				i.getPriorityScore(), i.getPriorityReason(),
				i.getDescription(), i.getLocation(), i.getIncidentTime(),
				i.getAttachmentName(), i.getAttachmentRef() != null,
				i.getRemarks(), i.isBlocksDelivery(),
				i.getStatus().name(), i.getAdminRemarks(), i.getReviewedByUsername(),
				i.getReviewedAt(), i.getResolvedAt(), i.getResolutionNotes(), i.getCreatedAt());
	}

	private IncidentType parseType(String val) {
		try {
			return IncidentType.valueOf(val.trim().toUpperCase());
		} catch (Exception e) {
			throw new IllegalArgumentException("Invalid incident type: " + val);
		}
	}

	private IncidentSeverity parseSeverity(String val) {
		try {
			return IncidentSeverity.valueOf(val.trim().toUpperCase());
		} catch (Exception e) {
			throw new IllegalArgumentException("Invalid incident severity: " + val);
		}
	}

	private String resolveDriverName(Driver d) {
		return d.getUser().getDisplayName() != null ? d.getUser().getDisplayName() : d.getUser().getUsername();
	}
}
