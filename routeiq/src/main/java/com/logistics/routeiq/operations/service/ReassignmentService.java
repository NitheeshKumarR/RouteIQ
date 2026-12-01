package com.logistics.routeiq.operations.service;

import com.logistics.routeiq.dispatch.entity.AssignmentEntity;
import com.logistics.routeiq.dispatch.model.Member3Dtos.ReassignmentExecutionResult;
import com.logistics.routeiq.dispatch.model.Member3Dtos.ReplacementRecommendationResponse;
import com.logistics.routeiq.dispatch.repository.AssignmentRepository;
import com.logistics.routeiq.dispatch.service.DispatchService;
import com.logistics.routeiq.model.Driver;
import com.logistics.routeiq.model.Vehicle;
import com.logistics.routeiq.operations.dto.Member4Dtos.*;
import com.logistics.routeiq.operations.model.DeliveryEvent;
import com.logistics.routeiq.operations.model.Incident;
import com.logistics.routeiq.operations.model.Incident.IncidentStatus;
import com.logistics.routeiq.operations.model.Incident.IncidentType;
import com.logistics.routeiq.operations.model.ReassignmentRequest;
import com.logistics.routeiq.operations.model.ReassignmentRequest.RequestStatus;
import com.logistics.routeiq.operations.repository.DeliveryEventRepository;
import com.logistics.routeiq.operations.repository.IncidentRepository;
import com.logistics.routeiq.operations.repository.ReassignmentRequestRepository;
import com.logistics.routeiq.repository.DriverRepository;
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
public class ReassignmentService {

	private final ReassignmentRequestRepository reassignmentRepository;
	private final IncidentRepository incidentRepository;
	private final AssignmentRepository assignmentRepository;
	private final DriverRepository driverRepository;
	private final VehicleRepository vehicleRepository;
	private final DeliveryEventRepository deliveryEventRepository;
	private final DispatchService dispatchService;
	private final NotificationService notificationService;

	public ReassignmentService(
			ReassignmentRequestRepository reassignmentRepository,
			IncidentRepository incidentRepository,
			AssignmentRepository assignmentRepository,
			DriverRepository driverRepository,
			VehicleRepository vehicleRepository,
			DeliveryEventRepository deliveryEventRepository,
			DispatchService dispatchService,
			NotificationService notificationService) {
		this.reassignmentRepository = reassignmentRepository;
		this.incidentRepository = incidentRepository;
		this.assignmentRepository = assignmentRepository;
		this.driverRepository = driverRepository;
		this.vehicleRepository = vehicleRepository;
		this.deliveryEventRepository = deliveryEventRepository;
		this.dispatchService = dispatchService;
		this.notificationService = notificationService;
	}

	/**
	 * Fetches replacement driver/vehicle recommendations strictly from Member 3.
	 */
	public ReplacementRecommendationResponse getRecommendationsForIncident(Long incidentId, List<Long> affectedParcelIds) {
		Incident incident = incidentRepository.findById(incidentId)
				.orElseThrow(() -> new NoSuchElementException("Incident not found: " + incidentId));
		if (incident.getAssignment() == null) {
			throw new IllegalStateException("Incident " + incident.getIncidentCode() + " is not linked to an active assignment");
		}
		return dispatchService.recommendReplacements(incident.getAssignment().getId(), affectedParcelIds);
	}

	@Transactional
	public ReassignmentRequestDto createRequest(CreateReassignmentRequestDto dto, String actorUsername, boolean isAdmin) {
		if (dto.incidentId() == null) {
			throw new IllegalArgumentException("Incident ID is required");
		}
		Incident incident = incidentRepository.findById(dto.incidentId())
				.orElseThrow(() -> new NoSuchElementException("Incident not found: " + dto.incidentId()));

		if (!isAdmin && !incident.getDriver().getUser().getUsername().equalsIgnoreCase(actorUsername)) {
			throw new AccessDeniedException("Cannot create reassignment request for another driver's incident");
		}
		if (incident.getStatus() == IncidentStatus.REJECTED) {
			throw new IllegalStateException("Cannot create reassignment for a rejected incident");
		}
		if (!incident.isBlocksDelivery()) {
			throw new IllegalStateException("Incident is non-blocking; mark incident blocking or review before reassignment");
		}

		AssignmentEntity origAssignment = dto.originalAssignmentId() != null
				? assignmentRepository.findById(dto.originalAssignmentId())
						.orElseThrow(() -> new NoSuchElementException("Assignment not found: " + dto.originalAssignmentId()))
				: incident.getAssignment();
		if (origAssignment == null) {
			throw new IllegalStateException("No original assignment linked to incident");
		}

		if (reassignmentRepository.existsByIncidentIdAndStatus(incident.getId(), RequestStatus.PENDING)
				|| reassignmentRepository.existsByOriginalAssignmentIdAndStatus(origAssignment.getId(), RequestStatus.PENDING)) {
			throw new IllegalStateException("A PENDING reassignment request already exists for this incident/assignment");
		}

		Driver proposedDriver = dto.proposedDriverId() != null
				? driverRepository.findById(dto.proposedDriverId())
						.orElseThrow(() -> new NoSuchElementException("Proposed driver not found"))
				: null;
		Vehicle proposedVehicle = dto.proposedVehicleId() != null
				? vehicleRepository.findById(dto.proposedVehicleId())
						.orElseThrow(() -> new NoSuchElementException("Proposed vehicle not found"))
				: null;

		ReassignmentRequest req = new ReassignmentRequest();
		req.setRequestCode(String.format("RASG-%d-%04d", LocalDate.now().getYear(), reassignmentRepository.count() + 1));
		req.setIncident(incident);
		req.setOriginalAssignment(origAssignment);
		req.setOriginalDriver(origAssignment.getDriver());
		req.setOriginalVehicle(origAssignment.getVehicle());
		req.setProposedDriver(proposedDriver);
		req.setProposedVehicle(proposedVehicle);
		req.setHostAssignmentId(dto.hostAssignmentId());
		if (dto.affectedParcelIds() != null && !dto.affectedParcelIds().isEmpty()) {
			req.setAffectedParcelIdsCsv(dto.affectedParcelIds().stream().map(String::valueOf).collect(Collectors.joining(",")));
		}
		req.setReason(dto.reason().trim());
		req.setStatus(RequestStatus.PENDING);

		ReassignmentRequest saved = reassignmentRepository.save(req);

		DeliveryEvent event = new DeliveryEvent(origAssignment.getDriver(), origAssignment, null,
				"REASSIGNMENT_REQUESTED",
				"Reassignment request " + saved.getRequestCode() + " created for " + incident.getIncidentCode(),
				incident.getLocation());
		event.setIncident(incident);
		event.setReassignmentRequest(saved);
		deliveryEventRepository.save(event);

		notificationService.notifyAdmins(
				"Reassignment Request: " + saved.getRequestCode(),
				"Review disruption reassignment for " + origAssignment.getAssignmentCode() + " (" + incident.getSeverity() + ")",
				"REASSIGNMENT", "CRITICAL", "REASSIGNMENT", saved.getId(), "Reassignment");

		return toDto(saved);
	}

	/**
	 * Atomic reassignment approval:
	 * 1. Validate PENDING status
	 * 2. Execute Member 3 assignment update & route recalculation
	 * 3. Persist APPROVED decision, DeliveryEvent, and notifications
	 * Any failure rolls back the entire transaction so state remains consistent.
	 */
	@Transactional
	public ReassignmentRequestDto approveRequest(Long requestId, ApproveReassignmentDto dto, String adminUsername) {
		ReassignmentRequest req = reassignmentRepository.findById(requestId)
				.orElseThrow(() -> new NoSuchElementException("Reassignment request not found: " + requestId));
		if (req.getStatus() != RequestStatus.PENDING) {
			throw new IllegalStateException("Reassignment request is already " + req.getStatus());
		}

		Long targetDriverId = dto != null && dto.proposedDriverId() != null
				? dto.proposedDriverId()
				: (req.getProposedDriver() != null ? req.getProposedDriver().getId() : null);
		Long targetVehicleId = dto != null && dto.proposedVehicleId() != null
				? dto.proposedVehicleId()
				: (req.getProposedVehicle() != null ? req.getProposedVehicle().getId() : null);
		Long hostAssignmentId = dto != null && dto.hostAssignmentId() != null
				? dto.hostAssignmentId()
				: req.getHostAssignmentId();
		List<Long> parcelIds = dto != null && dto.affectedParcelIds() != null && !dto.affectedParcelIds().isEmpty()
				? dto.affectedParcelIds()
				: parseCsvIds(req.getAffectedParcelIdsCsv());

		boolean vehicleDamaged = req.getIncident().getIncidentType() == IncidentType.VEHICLE_BREAKDOWN
				|| req.getIncident().getIncidentType() == IncidentType.VEHICLE_DAMAGE
				|| req.getIncident().getIncidentType() == IncidentType.ROAD_ACCIDENT;

		// Invoke Member 3 transactional assignment mutation
		ReassignmentExecutionResult exec = dispatchService.executeReassignment(
				req.getOriginalAssignment().getId(),
				parcelIds,
				targetDriverId,
				targetVehicleId,
				hostAssignmentId,
				vehicleDamaged,
				req.getIncident().getId(),
				req.getId(),
				adminUsername);

		Driver newDriver = driverRepository.findById(exec.newDriverId()).orElseThrow();
		Vehicle newVehicle = vehicleRepository.findById(exec.newVehicleId()).orElseThrow();

		req.setProposedDriver(newDriver);
		req.setProposedVehicle(newVehicle);
		req.setHostAssignmentId(hostAssignmentId);
		req.setStatus(RequestStatus.APPROVED);
		req.setDecidedByUsername(adminUsername);
		req.setDecidedAt(LocalDateTime.now());
		req.setResultingAssignmentId(exec.newOrHostAssignmentId());
		if (dto != null && dto.adminRemarks() != null) {
			req.setAdminRemarks(dto.adminRemarks().trim());
		}
		ReassignmentRequest saved = reassignmentRepository.save(req);

		if (req.getIncident().getStatus() == IncidentStatus.REPORTED
				|| req.getIncident().getStatus() == IncidentStatus.UNDER_REVIEW) {
			req.getIncident().setStatus(IncidentStatus.APPROVED);
			req.getIncident().setReviewedByUsername(adminUsername);
			req.getIncident().setReviewedAt(LocalDateTime.now());
			incidentRepository.save(req.getIncident());
		}

		DeliveryEvent event = new DeliveryEvent(newDriver, req.getOriginalAssignment(), null,
				"REASSIGNMENT_APPROVED",
				"Approved " + saved.getRequestCode() + ": " + exec.reassignedParcelIds().size()
						+ " parcel(s) reassigned to " + exec.newDriverName() + " (" + exec.newVehiclePlate() + ")",
				req.getIncident().getLocation());
		event.setIncident(req.getIncident());
		event.setReassignmentRequest(saved);
		deliveryEventRepository.save(event);

		notificationService.notifyUser(req.getOriginalDriver().getUser().getId(),
				"Reassignment Approved: " + saved.getRequestCode(),
				exec.reassignedParcelIds().size() + " parcel(s) transferred to " + exec.newDriverName() + ".",
				"REASSIGNMENT", "INFO", "REASSIGNMENT", saved.getId(), "my-incidents");

		notificationService.notifyUser(newDriver.getUser().getId(),
				"New Recovery Assignment: " + exec.assignmentCode(),
				"You have been assigned " + exec.reassignedParcelIds().size() + " recovery parcel(s) on vehicle " + exec.newVehiclePlate() + ".",
				"REASSIGNMENT", "CRITICAL", "ASSIGNMENT", exec.newOrHostAssignmentId(), "assigned-deliveries");

		return toDto(saved);
	}

	@Transactional
	public ReassignmentRequestDto rejectRequest(Long requestId, RejectReassignmentDto dto, String adminUsername) {
		if (dto == null || dto.adminRemarks() == null || dto.adminRemarks().isBlank()) {
			throw new IllegalArgumentException("Rejection reason is required");
		}
		ReassignmentRequest req = reassignmentRepository.findById(requestId)
				.orElseThrow(() -> new NoSuchElementException("Reassignment request not found: " + requestId));
		if (req.getStatus() != RequestStatus.PENDING) {
			throw new IllegalStateException("Reassignment request is already " + req.getStatus());
		}
		req.setStatus(RequestStatus.REJECTED);
		req.setAdminRemarks(dto.adminRemarks().trim());
		req.setDecidedByUsername(adminUsername);
		req.setDecidedAt(LocalDateTime.now());
		ReassignmentRequest saved = reassignmentRepository.save(req);

		DeliveryEvent event = new DeliveryEvent(req.getOriginalDriver(), req.getOriginalAssignment(), null,
				"REASSIGNMENT_REJECTED",
				"Rejected " + saved.getRequestCode() + ": " + saved.getAdminRemarks(),
				req.getIncident().getLocation());
		event.setIncident(req.getIncident());
		event.setReassignmentRequest(saved);
		deliveryEventRepository.save(event);

		notificationService.notifyUser(req.getOriginalDriver().getUser().getId(),
				"Reassignment Rejected: " + saved.getRequestCode(),
				"Your reassignment request was rejected: " + saved.getAdminRemarks(),
				"REASSIGNMENT", "WARNING", "REASSIGNMENT", saved.getId(), "my-incidents");

		return toDto(saved);
	}

	public List<ReassignmentRequestDto> listAll(String statusStr) {
		if (statusStr != null && !statusStr.isBlank() && !"ALL".equalsIgnoreCase(statusStr)) {
			RequestStatus st = RequestStatus.valueOf(statusStr.trim().toUpperCase());
			return reassignmentRepository.findByStatusOrderByCreatedAtDesc(st).stream().map(this::toDto).toList();
		}
		return reassignmentRepository.findAllByOrderByCreatedAtDesc().stream().map(this::toDto).toList();
	}

	public List<ReassignmentRequestDto> listForDriver(String driverUsername) {
		Driver d = driverRepository.findByUserUsernameIgnoreCase(driverUsername)
				.orElseThrow(() -> new AccessDeniedException("Driver profile not found"));
		return reassignmentRepository
				.findByOriginalDriverIdOrProposedDriverIdOrderByCreatedAtDesc(d.getId(), d.getId())
				.stream().map(this::toDto).toList();
	}

	public ReassignmentRequestDto getById(Long id, String username, boolean isAdmin) {
		ReassignmentRequest req = reassignmentRepository.findById(id)
				.orElseThrow(() -> new NoSuchElementException("Reassignment request not found: " + id));
		if (!isAdmin) {
			boolean involvesDriver = req.getOriginalDriver().getUser().getUsername().equalsIgnoreCase(username)
					|| (req.getProposedDriver() != null && req.getProposedDriver().getUser().getUsername().equalsIgnoreCase(username));
			if (!involvesDriver) {
				throw new AccessDeniedException("Cannot view another driver's reassignment request");
			}
		}
		return toDto(req);
	}

	private List<Long> parseCsvIds(String csv) {
		if (csv == null || csv.isBlank()) return List.of();
		return Arrays.stream(csv.split(","))
				.map(String::trim)
				.filter(s -> !s.isEmpty())
				.map(Long::valueOf)
				.toList();
	}

	private String resolveDriverName(Driver d) {
		if (d == null) return null;
		return d.getUser().getDisplayName() != null ? d.getUser().getDisplayName() : d.getUser().getUsername();
	}

	public ReassignmentRequestDto toDto(ReassignmentRequest r) {
		return new ReassignmentRequestDto(
				r.getId(), r.getRequestCode(),
				r.getIncident().getId(), r.getIncident().getIncidentCode(),
				r.getIncident().getSeverity().name(), r.getIncident().getIncidentType().name(),
				r.getOriginalAssignment().getId(), r.getOriginalAssignment().getAssignmentCode(),
				r.getOriginalDriver().getId(), resolveDriverName(r.getOriginalDriver()),
				r.getOriginalVehicle().getId(), r.getOriginalVehicle().getRegistrationNumber(),
				r.getProposedDriver() != null ? r.getProposedDriver().getId() : null,
				resolveDriverName(r.getProposedDriver()),
				r.getProposedVehicle() != null ? r.getProposedVehicle().getId() : null,
				r.getProposedVehicle() != null ? r.getProposedVehicle().getRegistrationNumber() : null,
				r.getHostAssignmentId(),
				parseCsvIds(r.getAffectedParcelIdsCsv()),
				r.getReason(), r.getStatus().name(), r.getAdminRemarks(),
				r.getDecidedByUsername(), r.getDecidedAt(), r.getResultingAssignmentId(),
				r.getCreatedAt());
	}
}
