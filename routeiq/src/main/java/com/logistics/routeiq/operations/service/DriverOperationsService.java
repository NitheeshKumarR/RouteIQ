package com.logistics.routeiq.operations.service;

import com.logistics.routeiq.dispatch.entity.AssignmentEntity;
import com.logistics.routeiq.dispatch.entity.AssignmentParcelEntity;
import com.logistics.routeiq.dispatch.entity.RouteEntity;
import com.logistics.routeiq.dispatch.entity.RouteStopEntity;
import com.logistics.routeiq.dispatch.repository.AssignmentParcelRepository;
import com.logistics.routeiq.dispatch.repository.AssignmentRepository;
import com.logistics.routeiq.dispatch.repository.RouteRepository;
import com.logistics.routeiq.dispatch.repository.RouteStopRepository;
import com.logistics.routeiq.model.Driver;
import com.logistics.routeiq.model.Vehicle.VehicleStatus;
import com.logistics.routeiq.operations.dto.Member4Dtos.*;
import com.logistics.routeiq.operations.model.DeliveryEvent;
import com.logistics.routeiq.operations.model.Incident.IncidentStatus;
import com.logistics.routeiq.operations.model.ReassignmentRequest.RequestStatus;
import com.logistics.routeiq.operations.repository.DeliveryEventRepository;
import com.logistics.routeiq.operations.repository.IncidentRepository;
import com.logistics.routeiq.operations.repository.ProofOfDeliveryRepository;
import com.logistics.routeiq.operations.repository.ReassignmentRequestRepository;
import com.logistics.routeiq.parcel.model.DeliveryAddress;
import com.logistics.routeiq.parcel.model.Parcel;
import com.logistics.routeiq.parcel.model.Parcel.ParcelStatus;
import com.logistics.routeiq.parcel.repository.ParcelRepository;
import com.logistics.routeiq.parcel.service.ParcelTrackingService;
import com.logistics.routeiq.repository.DriverRepository;
import com.logistics.routeiq.repository.VehicleRepository;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional(readOnly = true)
public class DriverOperationsService {

	private static final List<String> ACTIVE_ASSIGNMENT_STATUSES =
			List.of("ASSIGNED", "ROUTE_GENERATED", "DISPATCHED", "IN_PROGRESS");

	private final DriverRepository driverRepository;
	private final AssignmentRepository assignmentRepository;
	private final AssignmentParcelRepository assignmentParcelRepository;
	private final RouteRepository routeRepository;
	private final RouteStopRepository routeStopRepository;
	private final ParcelRepository parcelRepository;
	private final VehicleRepository vehicleRepository;
	private final DeliveryEventRepository deliveryEventRepository;
	private final IncidentRepository incidentRepository;
	private final ReassignmentRequestRepository reassignmentRepository;
	private final ProofOfDeliveryRepository podRepository;
	private final ParcelTrackingService parcelTrackingService;
	private final ProofOfDeliveryService podService;
	private final NotificationService notificationService;

	public DriverOperationsService(
			DriverRepository driverRepository,
			AssignmentRepository assignmentRepository,
			AssignmentParcelRepository assignmentParcelRepository,
			RouteRepository routeRepository,
			RouteStopRepository routeStopRepository,
			ParcelRepository parcelRepository,
			VehicleRepository vehicleRepository,
			DeliveryEventRepository deliveryEventRepository,
			IncidentRepository incidentRepository,
			ReassignmentRequestRepository reassignmentRepository,
			ProofOfDeliveryRepository podRepository,
			ParcelTrackingService parcelTrackingService,
			ProofOfDeliveryService podService,
			NotificationService notificationService) {
		this.driverRepository = driverRepository;
		this.assignmentRepository = assignmentRepository;
		this.assignmentParcelRepository = assignmentParcelRepository;
		this.routeRepository = routeRepository;
		this.routeStopRepository = routeStopRepository;
		this.parcelRepository = parcelRepository;
		this.vehicleRepository = vehicleRepository;
		this.deliveryEventRepository = deliveryEventRepository;
		this.incidentRepository = incidentRepository;
		this.reassignmentRepository = reassignmentRepository;
		this.podRepository = podRepository;
		this.parcelTrackingService = parcelTrackingService;
		this.podService = podService;
		this.notificationService = notificationService;
	}

	public DriverDashboardResponse getDashboard(String username) {
		Driver driver = requireApprovedActiveDriver(username);
		List<AssignedDeliveryDto> deliveries = getAssignedDeliveries(username, null);

		long total = deliveries.size();
		long pending = deliveries.stream()
				.filter(d -> "ASSIGNED".equals(d.parcelStatus()) || "CREATED".equals(d.parcelStatus())).count();
		long inProgress = deliveries.stream()
				.filter(d -> "IN_TRANSIT".equals(d.parcelStatus())
						|| "OUT_FOR_DELIVERY".equals(d.parcelStatus())
						|| "REASSIGNED".equals(d.parcelStatus())).count();
		long completed = deliveries.stream().filter(d -> "DELIVERED".equals(d.parcelStatus())).count();
		long failed = deliveries.stream()
				.filter(d -> "DELAYED".equals(d.parcelStatus())
						|| "EXCEPTION".equals(d.parcelStatus())
						|| "REASSIGNMENT_PENDING".equals(d.parcelStatus())).count();

		AssignmentEntity activeAsg = assignmentRepository
				.findByDriverIdAndStatusIn(driver.getId(), ACTIVE_ASSIGNMENT_STATUSES).stream()
				.findFirst().orElse(null);
		String routeCode = activeAsg != null
				? routeRepository.findFirstByAssignmentIdAndStatusNotOrderByVersionNumberDesc(activeAsg.getId(), "SUPERSEDED")
						.map(RouteEntity::getRouteCode).orElse(null)
				: null;

		long activeIncidents = incidentRepository.findByDriverIdOrderByCreatedAtDesc(driver.getId()).stream()
				.filter(i -> i.getStatus() != IncidentStatus.RESOLVED && i.getStatus() != IncidentStatus.REJECTED)
				.count();
		long pendingReassignments = reassignmentRepository
				.findByOriginalDriverIdOrProposedDriverIdOrderByCreatedAtDesc(driver.getId(), driver.getId()).stream()
				.filter(r -> r.getStatus() == RequestStatus.PENDING).count();

		List<NotificationDto> recentNotifs = notificationService.getNotificationsForUser(username).stream()
				.limit(6).toList();
		long unread = notificationService.getUnreadCount(username);
		List<DeliveryEventDto> recentEvents = deliveryEventRepository
				.findByDriverIdOrderByEventTimeDescIdDesc(driver.getId()).stream()
				.limit(10).map(DriverOperationsService::toEventDto).toList();

		return new DriverDashboardResponse(
				driver.getId(),
				resolveDriverName(driver),
				driver.getApprovalStatus(),
				driver.getStatus(),
				activeAsg != null ? activeAsg.getVehicle().getRegistrationNumber() : null,
				activeAsg != null ? activeAsg.getVehicle().getVehicleType().name() : null,
				activeAsg != null ? activeAsg.getId() : null,
				activeAsg != null ? activeAsg.getAssignmentCode() : null,
				routeCode,
				total, pending, inProgress, completed, failed,
				activeIncidents, pendingReassignments, unread,
				recentNotifs, recentEvents);
	}

	@Transactional
	public Map<String, String> updateAvailability(String username, String nextAvailability) {
		Driver driver = requireApprovedActiveDriver(username);
		String next = nextAvailability.trim().toUpperCase();
		if (!List.of("AVAILABLE", "BUSY", "UNAVAILABLE", "OFFLINE").contains(next)) {
			throw new IllegalArgumentException("Allowed availability states: AVAILABLE, BUSY, UNAVAILABLE, OFFLINE");
		}
		if (("AVAILABLE".equals(next) || "OFFLINE".equals(next))
				&& !assignmentRepository.findByDriverIdAndStatusIn(driver.getId(), List.of("DISPATCHED", "IN_PROGRESS")).isEmpty()) {
			throw new IllegalStateException("Cannot change availability to " + next + " while actively executing a dispatched route");
		}
		String previous = driver.getStatus();
		driver.setStatus(next);
		driverRepository.save(driver);

		deliveryEventRepository.save(new DeliveryEvent(
				driver, null, null, "AVAILABILITY_CHANGED",
				"Driver availability changed from " + previous + " to " + next, null));

		return Map.of("availabilityStatus", next);
	}

	public List<AssignedDeliveryDto> getAssignedDeliveries(String username, String statusFilter) {
		Driver driver = requireApprovedActiveDriver(username);
		List<AssignmentEntity> assignments = assignmentRepository.findByDriverIdOrderByCreatedAtDesc(driver.getId());
		List<AssignedDeliveryDto> result = new ArrayList<>();

		for (AssignmentEntity asg : assignments) {
			if ("CANCELLED".equals(asg.getStatus())) continue;
			RouteEntity route = routeRepository
					.findFirstByAssignmentIdAndStatusNotOrderByVersionNumberDesc(asg.getId(), "SUPERSEDED")
					.orElse(null);
			Map<Long, RouteStopEntity> stopByParcelId = new HashMap<>();
			if (route != null) {
				for (RouteStopEntity stop : routeStopRepository.findByRouteIdOrderByStopOrderAsc(route.getId())) {
					stopByParcelId.put(stop.getParcel().getId(), stop);
				}
			}

			for (AssignmentParcelEntity ap : assignmentParcelRepository.findByAssignmentIdAndActiveTrue(asg.getId())) {
				Parcel p = ap.getParcel();
				if (statusFilter != null && !statusFilter.isBlank() && !"ALL".equalsIgnoreCase(statusFilter)
						&& !p.getStatus().name().equalsIgnoreCase(statusFilter.trim())) {
					continue;
				}
				DeliveryAddress addr = p.getDeliveryAddress();
				RouteStopEntity stop = stopByParcelId.get(p.getId());
				result.add(new AssignedDeliveryDto(
						p.getId(),
						p.getTrackingNumber(),
						asg.getId(),
						asg.getAssignmentCode(),
						route != null ? route.getId() : null,
						stop != null ? stop.getId() : null,
						stop != null ? stop.getStopOrder() : null,
						stop != null ? stop.getStatus() : null,
						p.getStatus().name(),
						p.getRecipientName(),
						p.getRecipientPhone(),
						addr.getAddressLine1(),
						addr.getCity(),
						addr.getState(),
						addr.getPostalCode(),
						addr.getLatitude(),
						addr.getLongitude(),
						p.getWeightKg(),
						p.getDeliveryInstructions(),
						p.getDeliveryDeadline(),
						asg.getVehicle().getRegistrationNumber(),
						stop != null ? stop.getEstimatedArrival() : null,
						podRepository.existsByParcelId(p.getId())));
			}
		}
		result.sort(Comparator.comparing(AssignedDeliveryDto::stopOrder, Comparator.nullsLast(Comparator.naturalOrder())));
		return result;
	}

	@Transactional
	public AssignedDeliveryDto updateDeliveryProgress(
			Long parcelId,
			String actionRaw,
			String reason,
			String location,
			String recipientName,
			Boolean recipientConfirmed,
			String remarks,
			MultipartFile podFile,
			String username) {

		Driver driver = requireApprovedActiveDriver(username);
		Parcel parcel = parcelRepository.findById(parcelId)
				.orElseThrow(() -> new NoSuchElementException("Parcel not found: " + parcelId));

		if (parcel.getCurrentDriverId() == null || !parcel.getCurrentDriverId().equals(driver.getId())) {
			throw new AccessDeniedException("You are not assigned to parcel " + parcel.getTrackingNumber());
		}
		if (parcel.getStatus() == ParcelStatus.DELIVERED || parcel.getStatus() == ParcelStatus.CANCELLED) {
			throw new IllegalStateException("Parcel is already in terminal state " + parcel.getStatus());
		}

		AssignmentEntity assignment = parcel.getCurrentAssignmentId() != null
				? assignmentRepository.findById(parcel.getCurrentAssignmentId()).orElse(null)
				: null;
		RouteEntity route = assignment != null
				? routeRepository.findFirstByAssignmentIdAndStatusNotOrderByVersionNumberDesc(assignment.getId(), "SUPERSEDED").orElse(null)
				: null;
		RouteStopEntity stop = route != null
				? routeStopRepository.findByRouteIdAndParcelId(route.getId(), parcel.getId()).orElse(null)
				: null;

		String action = actionRaw.trim().toUpperCase();
		String loc = location != null && !location.isBlank() ? location.trim() : parcel.getDeliveryAddress().getCity();
		Long actorUserId = driver.getUser().getId();
		String actorName = resolveDriverName(driver);

		switch (action) {
			case "ROUTE_STARTED", "START" -> {
				if (assignment != null && ("ASSIGNED".equals(assignment.getStatus())
						|| "ROUTE_GENERATED".equals(assignment.getStatus())
						|| "DISPATCHED".equals(assignment.getStatus()))) {
					assignment.setStatus("IN_PROGRESS");
					if (assignment.getDispatchedAt() == null) assignment.setDispatchedAt(LocalDateTime.now());
					assignmentRepository.save(assignment);
				}
				if (route != null) {
					route.setStatus("ACTIVE");
					routeRepository.save(route);
				}
				parcelTrackingService.recordEvent(parcel.getId(), "OUT_FOR_DELIVERY", ParcelStatus.OUT_FOR_DELIVERY,
						"Driver " + actorName + " started delivery route", loc,
						"DRIVER_OPERATIONS", actorUserId, actorName,
						assignment != null ? assignment.getId() : null, driver.getId(), null, null, null);
				deliveryEventRepository.save(new DeliveryEvent(driver, assignment, parcel, "ROUTE_STARTED",
						"Started route for parcel " + parcel.getTrackingNumber(), loc));
			}
			case "ARRIVED" -> {
				if (stop != null) {
					stop.setStatus("ARRIVED");
					stop.setActualArrivalAt(LocalDateTime.now());
					routeStopRepository.save(stop);
				}
				parcelTrackingService.recordEvent(parcel.getId(), "DRIVER_ARRIVED", ParcelStatus.OUT_FOR_DELIVERY,
						"Driver arrived at delivery destination", loc,
						"DRIVER_OPERATIONS", actorUserId, actorName,
						assignment != null ? assignment.getId() : null, driver.getId(), null, null, null);
				deliveryEventRepository.save(new DeliveryEvent(driver, assignment, parcel, "ARRIVED",
						"Arrived at stop for parcel " + parcel.getTrackingNumber(), loc));
			}
			case "IN_TRANSIT" -> {
				parcelTrackingService.recordEvent(parcel.getId(), "IN_TRANSIT", ParcelStatus.IN_TRANSIT,
						"Parcel in transit with driver " + actorName, loc,
						"DRIVER_OPERATIONS", actorUserId, actorName,
						assignment != null ? assignment.getId() : null, driver.getId(), null, null, null);
				deliveryEventRepository.save(new DeliveryEvent(driver, assignment, parcel, "IN_TRANSIT",
						"Parcel in transit: " + parcel.getTrackingNumber(), loc));
			}
			case "DELIVERED" -> {
				podService.recordPod(parcel, assignment, driver, recipientName, recipientConfirmed, remarks, loc, podFile);
				if (stop != null) {
					stop.setStatus("COMPLETED");
					stop.setCompletedAt(LocalDateTime.now());
					routeStopRepository.save(stop);
				}
				parcelTrackingService.recordEvent(parcel.getId(), "DELIVERED", ParcelStatus.DELIVERED,
						"Delivered and signed by " + recipientName.trim(), loc,
						"DRIVER_OPERATIONS", actorUserId, actorName,
						assignment != null ? assignment.getId() : null, driver.getId(), null, null,
						"POD-DELIV-" + parcel.getId());
				deliveryEventRepository.save(new DeliveryEvent(driver, assignment, parcel, "POD_SUBMITTED",
						"Proof of delivery submitted for " + parcel.getTrackingNumber() + " (recipient: " + recipientName.trim() + ")", loc));
				deliveryEventRepository.save(new DeliveryEvent(driver, assignment, parcel, "DELIVERY_COMPLETED",
						"Completed delivery of " + parcel.getTrackingNumber(), loc));
				notificationService.notifyUser(parcel.getCustomerId(),
						"Parcel Delivered: " + parcel.getTrackingNumber(),
						"Your parcel was delivered to " + recipientName.trim() + ".",
						"DELIVERY", "INFO", "PARCEL", parcel.getId(), "parcel-details");
				checkAndCompleteAssignment(assignment);
			}
			case "DELIVERY_FAILED", "DELIVERY_EXCEPTION" -> {
				if (reason == null || reason.isBlank()) {
					throw new IllegalArgumentException("A mandatory reason is required when reporting a delivery failure or exception");
				}
				ParcelStatus targetParcelStatus = "DELIVERY_EXCEPTION".equals(action)
						? ParcelStatus.EXCEPTION : ParcelStatus.DELAYED;
				if (stop != null) {
					stop.setStatus("FAILED");
					routeStopRepository.save(stop);
				}
				parcelTrackingService.recordEvent(parcel.getId(), action, targetParcelStatus,
						"Delivery attempt unsuccessful: " + reason.trim(), loc,
						"DRIVER_OPERATIONS", actorUserId, actorName,
						assignment != null ? assignment.getId() : null, driver.getId(), null, null, null);
				deliveryEventRepository.save(new DeliveryEvent(driver, assignment, parcel, action,
						"Delivery failed for " + parcel.getTrackingNumber() + ": " + reason.trim(), loc));
				notificationService.notifyAdmins("Delivery Exception: " + parcel.getTrackingNumber(),
						"Driver " + actorName + " reported " + action + ": " + reason.trim(),
						"DELIVERY", "WARNING", "PARCEL", parcel.getId(), "Parcel Management");
			}
			default -> throw new IllegalArgumentException("Unsupported delivery progress action: " + actionRaw);
		}

		return getAssignedDeliveries(username, null).stream()
				.filter(d -> d.parcelId().equals(parcelId))
				.findFirst()
				.orElseGet(() -> {
					Parcel refreshed = parcelRepository.findById(parcelId).orElseThrow();
					DeliveryAddress addr = refreshed.getDeliveryAddress();
					return new AssignedDeliveryDto(
							refreshed.getId(), refreshed.getTrackingNumber(),
							assignment != null ? assignment.getId() : null,
							assignment != null ? assignment.getAssignmentCode() : null,
							route != null ? route.getId() : null,
							stop != null ? stop.getId() : null,
							stop != null ? stop.getStopOrder() : null,
							stop != null ? stop.getStatus() : null,
							refreshed.getStatus().name(),
							refreshed.getRecipientName(), refreshed.getRecipientPhone(),
							addr.getAddressLine1(), addr.getCity(), addr.getState(), addr.getPostalCode(),
							addr.getLatitude(), addr.getLongitude(),
							refreshed.getWeightKg(), refreshed.getDeliveryInstructions(),
							refreshed.getDeliveryDeadline(),
							assignment != null ? assignment.getVehicle().getRegistrationNumber() : null,
							stop != null ? stop.getEstimatedArrival() : null,
							podRepository.existsByParcelId(refreshed.getId()));
				});
	}

	private void checkAndCompleteAssignment(AssignmentEntity assignment) {
		if (assignment == null) return;
		List<AssignmentParcelEntity> activeParcels = assignmentParcelRepository.findByAssignmentIdAndActiveTrue(assignment.getId());
		boolean allTerminal = activeParcels.stream().allMatch(ap ->
				ap.getParcel().getStatus() == ParcelStatus.DELIVERED || ap.getParcel().getStatus() == ParcelStatus.CANCELLED);
		if (allTerminal && !activeParcels.isEmpty()) {
			assignment.setStatus("COMPLETED");
			assignment.setCompletedAt(LocalDateTime.now());
			assignmentRepository.save(assignment);

			if (assignment.getVehicle().getStatus() == VehicleStatus.IN_USE) {
				assignment.getVehicle().setStatus(VehicleStatus.AVAILABLE);
				vehicleRepository.save(assignment.getVehicle());
			}
			Driver d = assignment.getDriver();
			if ("BUSY".equalsIgnoreCase(d.getStatus())) {
				d.setStatus("AVAILABLE");
				driverRepository.save(d);
			}
			routeRepository.findFirstByAssignmentIdAndStatusNotOrderByVersionNumberDesc(assignment.getId(), "SUPERSEDED")
					.ifPresent(r -> {
						r.setStatus("COMPLETED");
						routeRepository.save(r);
					});
		}
	}

	public List<DeliveryEventDto> getDeliveryHistory(String username) {
		Driver driver = requireApprovedActiveDriver(username);
		return deliveryEventRepository.findByDriverIdOrderByEventTimeDescIdDesc(driver.getId()).stream()
				.map(DriverOperationsService::toEventDto)
				.toList();
	}

	public List<DeliveryEventDto> getAllOperationalEvents() {
		return deliveryEventRepository.findTop50ByOrderByEventTimeDescIdDesc().stream()
				.map(DriverOperationsService::toEventDto)
				.toList();
	}

	public DriverPerformanceResponse getPerformanceInsights(String username) {
		Driver driver = requireApprovedActiveDriver(username);
		List<DeliveryEvent> events = deliveryEventRepository.findByDriverIdOrderByEventTimeDescIdDesc(driver.getId());
		long completed = events.stream().filter(e -> "DELIVERY_COMPLETED".equals(e.getEventType())).count();
		long failed = events.stream()
				.filter(e -> "DELIVERY_FAILED".equals(e.getEventType()) || "DELIVERY_EXCEPTION".equals(e.getEventType()))
				.count();
		long onTime = events.stream()
				.filter(e -> "DELIVERY_COMPLETED".equals(e.getEventType()) && e.getParcel() != null)
				.filter(e -> e.getParcel().getDeliveryDeadline() == null
						|| (e.getParcel().getDeliveredAt() != null
								&& !e.getParcel().getDeliveredAt().isAfter(e.getParcel().getDeliveryDeadline())))
				.count();
		double rate = completed == 0 ? 100.0 : Math.round((onTime * 1000.0) / completed) / 10.0;
		long incidents = incidentRepository.findByDriverIdOrderByCreatedAtDesc(driver.getId()).size();
		return new DriverPerformanceResponse(completed, failed, onTime, rate, incidents);
	}

	public Driver requireApprovedActiveDriver(String username) {
		Driver driver = driverRepository.findByUserUsernameIgnoreCase(username)
				.orElseThrow(() -> new AccessDeniedException("Driver profile not found"));
		if (!driver.isApproved() || !driver.getUser().isEnabled()
				|| !"ACTIVE".equalsIgnoreCase(driver.getUser().getAccountStatus())) {
			throw new AccessDeniedException("Driver account is not approved and active");
		}
		return driver;
	}

	private String resolveDriverName(Driver driver) {
		return driver.getUser().getDisplayName() != null
				? driver.getUser().getDisplayName()
				: driver.getUser().getUsername();
	}

	public static DeliveryEventDto toEventDto(DeliveryEvent e) {
		String dName = e.getDriver().getUser().getDisplayName() != null
				? e.getDriver().getUser().getDisplayName()
				: e.getDriver().getUser().getUsername();
		return new DeliveryEventDto(
				e.getId(), e.getDriver().getId(), dName,
				e.getAssignment() != null ? e.getAssignment().getId() : null,
				e.getParcel() != null ? e.getParcel().getId() : null,
				e.getParcel() != null ? e.getParcel().getTrackingNumber() : null,
				e.getEventType(), e.getDescription(), e.getLocation(), e.getEventTime());
	}
}
