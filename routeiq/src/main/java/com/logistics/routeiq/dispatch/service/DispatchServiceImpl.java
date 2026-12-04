package com.logistics.routeiq.dispatch.service;

import com.logistics.routeiq.dispatch.entity.*;
import com.logistics.routeiq.dispatch.model.*;
import com.logistics.routeiq.dispatch.model.Member3Dtos.*;
import com.logistics.routeiq.dispatch.repository.*;
import com.logistics.routeiq.model.Driver;
import com.logistics.routeiq.model.User;
import com.logistics.routeiq.model.Vehicle;
import com.logistics.routeiq.model.Vehicle.VehicleStatus;
import com.logistics.routeiq.parcel.dto.Member2Dtos.ParcelSummaryResponse;
import com.logistics.routeiq.parcel.model.DeliveryAddress;
import com.logistics.routeiq.parcel.model.Parcel;
import com.logistics.routeiq.parcel.model.Parcel.ParcelStatus;
import com.logistics.routeiq.parcel.repository.ParcelRepository;
import com.logistics.routeiq.parcel.service.ParcelService;
import com.logistics.routeiq.parcel.service.ParcelTrackingService;
import com.logistics.routeiq.repository.DriverRepository;
import com.logistics.routeiq.repository.UserRepository;
import com.logistics.routeiq.repository.VehicleRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DispatchServiceImpl implements DispatchService {

	private static final List<String> ACTIVE_ASSIGNMENT_STATUSES =
			List.of("PENDING", "ASSIGNED", "ROUTE_GENERATED", "DISPATCHED", "IN_PROGRESS");
	private static final List<String> ACTIVE_CLUSTER_STATUSES =
			List.of("PENDING", "ACTIVE", "OPTIMIZED", "ASSIGNED", "DISPATCHED");
	private static final String[] CLUSTER_COLORS = {"#2F65F6", "#16B979", "#F59A18", "#7354E8", "#0EA5E9", "#EC4899"};

	private static final Map<String, double[]> KNOWN_CITY_COORDS = Map.ofEntries(
			Map.entry("chennai", new double[]{13.0827, 80.2707}),
			Map.entry("kumbakonam", new double[]{10.9601, 79.3845}),
			Map.entry("thanjavur", new double[]{10.7870, 79.1378}),
			Map.entry("trichy", new double[]{10.7905, 78.7047}),
			Map.entry("tiruchirappalli", new double[]{10.7905, 78.7047}),
			Map.entry("madurai", new double[]{9.9252, 78.1198}),
			Map.entry("coimbatore", new double[]{11.0168, 76.9558}),
			Map.entry("salem", new double[]{11.6643, 78.1460}),
			Map.entry("erode", new double[]{11.3410, 77.7172}),
			Map.entry("tiruppur", new double[]{11.1085, 77.3411}),
			Map.entry("vellore", new double[]{12.9165, 79.1325}),
			Map.entry("tirunelveli", new double[]{8.7139, 77.7567}),
			Map.entry("thoothukudi", new double[]{8.7642, 78.1348}),
			Map.entry("nagercoil", new double[]{8.1833, 77.4119}),
			Map.entry("puducherry", new double[]{11.9416, 79.8083}),
			Map.entry("pondicherry", new double[]{11.9416, 79.8083}),
			Map.entry("hosur", new double[]{12.7409, 77.8253}),
			Map.entry("karur", new double[]{10.9601, 78.0766}),
			Map.entry("dindigul", new double[]{10.3673, 77.9803}),
			Map.entry("cuddalore", new double[]{11.7480, 79.7714}),
			Map.entry("kanchipuram", new double[]{12.8342, 79.7036}),
			Map.entry("bengaluru", new double[]{12.9716, 77.5946}),
			Map.entry("bangalore", new double[]{12.9716, 77.5946}),
			Map.entry("mysuru", new double[]{12.2958, 76.6394}),
			Map.entry("mysore", new double[]{12.2958, 76.6394}),
			Map.entry("hyderabad", new double[]{17.3850, 78.4867}),
			Map.entry("vijayawada", new double[]{16.5062, 80.6480}),
			Map.entry("visakhapatnam", new double[]{17.6868, 83.2185}),
			Map.entry("kochi", new double[]{9.9312, 76.2673}),
			Map.entry("thiruvananthapuram", new double[]{8.5241, 76.9366}),
			Map.entry("mumbai", new double[]{19.0760, 72.8777}),
			Map.entry("pune", new double[]{18.5204, 73.8567}),
			Map.entry("delhi", new double[]{28.6139, 77.2090}),
			Map.entry("new delhi", new double[]{28.6139, 77.2090}),
			Map.entry("noida", new double[]{28.5355, 77.3910}),
			Map.entry("gurugram", new double[]{28.4595, 77.0266}),
			Map.entry("ahmedabad", new double[]{23.0225, 72.5714}),
			Map.entry("surat", new double[]{21.1702, 72.8311}),
			Map.entry("jaipur", new double[]{26.9124, 75.7873}),
			Map.entry("kolkata", new double[]{22.5726, 88.3639})
	);

	private final ClusterRepository clusterRepository;
	private final ClusterParcelRepository clusterParcelRepository;
	private final AssignmentRepository assignmentRepository;
	private final AssignmentParcelRepository assignmentParcelRepository;
	private final RouteRepository routeRepository;
	private final RouteStopRepository routeStopRepository;
	private final DispatchAuditLogRepository dispatchAuditRepository;
	private final ParcelRepository parcelRepository;
	private final DriverRepository driverRepository;
	private final VehicleRepository vehicleRepository;
	private final UserRepository userRepository;
	private final ParcelTrackingService parcelTrackingService;
	private final ParcelService parcelService;

	@Value("${routeiq.dispatch.average-speed-kmh:32.0}")
	private double averageSpeedKmh;

	@Value("${routeiq.dispatch.cluster-eps-km:4.5}")
	private double defaultClusterEpsKm;

	@Value("${routeiq.dispatch.cluster-min-pts:1}")
	private int defaultClusterMinPts;

	public DispatchServiceImpl(
			ClusterRepository clusterRepository,
			ClusterParcelRepository clusterParcelRepository,
			AssignmentRepository assignmentRepository,
			AssignmentParcelRepository assignmentParcelRepository,
			RouteRepository routeRepository,
			RouteStopRepository routeStopRepository,
			DispatchAuditLogRepository dispatchAuditRepository,
			ParcelRepository parcelRepository,
			DriverRepository driverRepository,
			VehicleRepository vehicleRepository,
			UserRepository userRepository,
			ParcelTrackingService parcelTrackingService,
			ParcelService parcelService) {
		this.clusterRepository = clusterRepository;
		this.clusterParcelRepository = clusterParcelRepository;
		this.assignmentRepository = assignmentRepository;
		this.assignmentParcelRepository = assignmentParcelRepository;
		this.routeRepository = routeRepository;
		this.routeStopRepository = routeStopRepository;
		this.dispatchAuditRepository = dispatchAuditRepository;
		this.parcelRepository = parcelRepository;
		this.driverRepository = driverRepository;
		this.vehicleRepository = vehicleRepository;
		this.userRepository = userRepository;
		this.parcelTrackingService = parcelTrackingService;
		this.parcelService = parcelService;
	}

	// ==================== DASHBOARD & ANALYTICS ====================

	@Override
	public DashboardSummary getDashboardSummary() {
		long totalParcels = parcelRepository.count();
		long activeDrivers = driverRepository.countByApprovalStatusAndStatus("APPROVED", "AVAILABLE")
				+ driverRepository.countByApprovalStatusAndStatus("APPROVED", "BUSY");
		long availableVehicles = vehicleRepository.countByStatus(VehicleStatus.AVAILABLE);
		long completedDeliveries = parcelRepository.countByStatus(ParcelStatus.DELIVERED);

		List<AlertItem> alerts = new ArrayList<>();
		for (AssignmentEntity a : assignmentRepository.findByStatusInOrderByCreatedAtDesc(ACTIVE_ASSIGNMENT_STATUSES)) {
			if (a.getCapacityUtilizationPercentage() >= 85.0) {
				alerts.add(new AlertItem(
						"CAP-" + a.getId(),
						"Vehicle Near Capacity",
						a.getVehicle().getRegistrationNumber() + " (" + resolveDriverName(a.getDriver()) + ") is at "
								+ a.getCapacityUtilizationPercentage() + "% payload capacity.",
						"WARNING",
						a.getUpdatedAt() != null ? a.getUpdatedAt().toString() : "Recent"));
			}
		}
		List<Vehicle> expiringVehicles = vehicleRepository.findWithDocumentsExpiringBy(LocalDate.now().plusDays(14));
		if (!expiringVehicles.isEmpty()) {
			alerts.add(new AlertItem(
					"DOC-EXP",
					"Fleet Document Expiry Alert",
					expiringVehicles.size() + " vehicle(s) have expired or expiring insurance/fitness/pollution certificates.",
					"WARNING",
					"Today"));
		}

		List<ActivityItem> activity = dispatchAuditRepository.findTop30ByOrderByCreatedAtDesc().stream()
				.limit(8)
				.map(log -> new ActivityItem(
						log.getCreatedAt().format(DateTimeFormatter.ofPattern("HH:mm")),
						log.getAction(),
						log.getDetails()))
				.toList();

		DeliveryAnalyticsData analytics = buildWeeklyAnalytics();

		return new DashboardSummary(
				totalParcels,
				activeDrivers,
				availableVehicles,
				completedDeliveries,
				"Online",
				alerts.size(),
				alerts,
				activity,
				analytics);
	}

	private DeliveryAnalyticsData buildWeeklyAnalytics() {
		List<Parcel> all = parcelRepository.findAll();
		LocalDate today = LocalDate.now();
		List<String> labels = new ArrayList<>();
		List<Integer> completed = new ArrayList<>();
		List<Double> onTime = new ArrayList<>();

		long totalDelivered = 0;
		long totalOnTime = 0;

		for (int i = 6; i >= 0; i--) {
			LocalDate day = today.minusDays(i);
			labels.add(day.getDayOfWeek().name().substring(0, 3));
			List<Parcel> dayDelivered = all.stream()
					.filter(p -> p.getDeliveredAt() != null && p.getDeliveredAt().toLocalDate().equals(day))
					.toList();
			completed.add(dayDelivered.size());
			long onTimeCount = dayDelivered.stream()
					.filter(p -> p.getDeliveryDeadline() == null || !p.getDeliveredAt().isAfter(p.getDeliveryDeadline()))
					.count();
			totalDelivered += dayDelivered.size();
			totalOnTime += onTimeCount;
			double pct = dayDelivered.isEmpty() ? 100.0 : Math.round((onTimeCount * 1000.0) / dayDelivered.size()) / 10.0;
			onTime.add(pct);
		}
		double overall = totalDelivered == 0 ? 100.0 : Math.round((totalOnTime * 1000.0) / totalDelivered) / 10.0;
		return new DeliveryAnalyticsData("7 Days", labels, completed, onTime, overall);
	}

	@Override
	public DispatchAnalyticsResponse getDispatchAnalytics() {
		long totalClusters = clusterRepository.count();
		long assignedClusters = clusterRepository.countByStatusIn(List.of("ASSIGNED", "DISPATCHED", "COMPLETED"));
		long pendingAssignments = assignmentRepository.countByStatus("PENDING") + assignmentRepository.countByStatus("ASSIGNED");
		long activeDispatches = assignmentRepository.countByStatusIn(List.of("ROUTE_GENERATED", "DISPATCHED", "IN_PROGRESS"));
		long completedDispatches = assignmentRepository.countByStatus("COMPLETED");
		long cancelledDispatches = assignmentRepository.countByStatus("CANCELLED");

		List<RouteEntity> activeRoutes = routeRepository.findByStatusNotOrderByCreatedAtDesc("SUPERSEDED");
		double avgDist = activeRoutes.stream()
				.mapToDouble(RouteEntity::getTotalDistanceKm)
				.average().orElse(0.0);
		List<AssignmentEntity> allAsg = assignmentRepository.findAll();
		double avgUtil = allAsg.stream()
				.filter(a -> !"CANCELLED".equalsIgnoreCase(a.getStatus()))
				.mapToDouble(AssignmentEntity::getCapacityUtilizationPercentage)
				.average().orElse(0.0);

		return new DispatchAnalyticsResponse(
				totalClusters, assignedClusters, pendingAssignments, activeDispatches,
				completedDispatches, cancelledDispatches, activeRoutes.size(),
				Math.round(avgDist * 100.0) / 100.0,
				Math.round(avgUtil * 10.0) / 10.0);
	}

	// ==================== CLUSTERING ====================

	@Override
	@Transactional
	public ClusterGenerationResult generateClusters(Double epsKm, Integer minPts, String actorUsername) {
		double effectiveEps = (epsKm != null && epsKm > 0) ? epsKm : defaultClusterEpsKm;
		int effectiveMinPts = (minPts != null && minPts >= 1) ? minPts : defaultClusterMinPts;

		List<Parcel> readyParcels = parcelRepository.findUnassignedCreatedParcels();
		Set<Long> alreadyClustered = new HashSet<>(
				clusterParcelRepository.findParcelIdsInClusterStatuses(ACTIVE_CLUSTER_STATUSES));

		List<Parcel> eligibleWithCoords = new ArrayList<>();
		List<String> needsGeocoding = new ArrayList<>();

		for (Parcel p : readyParcels) {
			if (alreadyClustered.contains(p.getId())) continue;
			DeliveryAddress addr = p.getDeliveryAddress();
			if (addr.getLatitude() == null || addr.getLongitude() == null) {
				double[] resolved = resolveCityFallbackCoordinates(addr.getCity(), p.getId());
				if (resolved != null) {
					addr.setLatitude(resolved[0]);
					addr.setLongitude(resolved[1]);
					eligibleWithCoords.add(p);
				} else {
					needsGeocoding.add(p.getTrackingNumber());
				}
			} else {
				eligibleWithCoords.add(p);
			}
		}

		if (eligibleWithCoords.isEmpty()) {
			return new ClusterGenerationResult(0, 0, needsGeocoding.size(), needsGeocoding, List.of());
		}

		Map<Long, Parcel> parcelMap = eligibleWithCoords.stream().collect(Collectors.toMap(Parcel::getId, p -> p));
		List<GeoUtils.GeoPoint> points = eligibleWithCoords.stream()
				.map(p -> new GeoUtils.GeoPoint(p.getId(), p.getDeliveryAddress().getLatitude(), p.getDeliveryAddress().getLongitude()))
				.toList();

		List<List<GeoUtils.GeoPoint>> rawGroups = GeoUtils.dbscan(points, effectiveEps, effectiveMinPts);
		List<Cluster> createdDtos = new ArrayList<>();
		int clusteredCount = 0;

		long seq = clusterRepository.count();
		int year = LocalDate.now().getYear();
		int idx = 0;
		for (List<GeoUtils.GeoPoint> group : rawGroups) {
			idx++;
			List<Parcel> groupParcels = group.stream().map(pt -> parcelMap.get(pt.id())).toList();
			double centerLat = group.stream().mapToDouble(GeoUtils.GeoPoint::lat).average().orElse(0.0);
			double centerLon = group.stream().mapToDouble(GeoUtils.GeoPoint::lon).average().orElse(0.0);
			double maxRadiusM = group.stream()
					.mapToDouble(pt -> GeoUtils.haversineKm(centerLat, centerLon, pt.lat(), pt.lon()) * 1000.0)
					.max().orElse(500.0) + 400.0;
			double totalWeight = groupParcels.stream().mapToDouble(p -> p.getWeightKg().doubleValue()).sum();
			String zone = groupParcels.get(0).getDeliveryAddress().getCity();
			String priority = computeClusterPriority(groupParcels);

			String clusterCode = generateUniqueClusterCode(year, seq + idx);
			ClusterEntity cluster = new ClusterEntity();
			cluster.setClusterCode(clusterCode);
			cluster.setName(zone + " Zone #" + extractCodeNumber(clusterCode, seq + idx));
			cluster.setZone(zone);
			cluster.setParcelCount(groupParcels.size());
			cluster.setTotalWeightKg(Math.round(totalWeight * 100.0) / 100.0);
			cluster.setCenterLatitude(Math.round(centerLat * 100000.0) / 100000.0);
			cluster.setCenterLongitude(Math.round(centerLon * 100000.0) / 100000.0);
			cluster.setRadiusMeters(Math.round(maxRadiusM));
			cluster.setStatus("ACTIVE");
			cluster.setColor(CLUSTER_COLORS[(int) ((seq + idx - 1) % CLUSTER_COLORS.length)]);
			cluster.setPriority(priority);
			ClusterEntity savedCluster = clusterRepository.save(cluster);

			for (Parcel p : groupParcels) {
				clusterParcelRepository.save(new ClusterParcelEntity(savedCluster, p));
				clusteredCount++;
			}
			createdDtos.add(toClusterDto(savedCluster));
		}

		audit(actorUsername, "CLUSTERS_GENERATED", "CLUSTER", null,
				"Generated " + createdDtos.size() + " DBSCAN cluster(s) covering " + clusteredCount
						+ " parcels (skipped " + needsGeocoding.size() + " missing coordinates)");

		return new ClusterGenerationResult(
				createdDtos.size(), clusteredCount, needsGeocoding.size(), needsGeocoding, createdDtos);
	}

	private String computeClusterPriority(List<Parcel> parcels) {
		LocalDateTime soon = LocalDateTime.now().plusHours(12);
		LocalDateTime urgent = LocalDateTime.now().plusHours(4);
		if (parcels.stream().anyMatch(p -> p.getDeliveryDeadline() != null && p.getDeliveryDeadline().isBefore(urgent))) {
			return "EXPRESS";
		}
		if (parcels.stream().anyMatch(p -> p.getDeliveryDeadline() != null && p.getDeliveryDeadline().isBefore(soon))) {
			return "HIGH";
		}
		return "NORMAL";
	}

	@Override
	public List<Cluster> getAllClusters() {
		return clusterRepository.findAllByOrderByCreatedAtDesc().stream().map(this::toClusterDto).toList();
	}

	@Override
	public Cluster getClusterById(Long id) {
		return clusterRepository.findById(id).map(this::toClusterDto).orElse(null);
	}

	@Override
	public List<ParcelSummaryResponse> getClusterParcels(Long clusterId) {
		if (!clusterRepository.existsById(clusterId)) {
			throw new NoSuchElementException("Cluster not found: " + clusterId);
		}
		return clusterParcelRepository.findByClusterId(clusterId).stream()
				.map(cp -> parcelService.toSummaryDto(cp.getParcel()))
				.toList();
	}

	@Override
	public List<VehicleFitDto> getSuitableVehiclesForCluster(Long clusterId) {
		ClusterEntity cluster = clusterRepository.findById(clusterId)
				.orElseThrow(() -> new NoSuchElementException("Cluster not found: " + clusterId));
		double weight = cluster.getTotalWeightKg();
		LocalDate today = LocalDate.now();
		return vehicleRepository.findByStatus(VehicleStatus.AVAILABLE).stream()
				.filter(v -> assignmentRepository.findByVehicleIdAndStatusIn(v.getId(), ACTIVE_ASSIGNMENT_STATUSES).isEmpty())
				.map(v -> {
					double maxLoad = v.getMaxLoadCapacityKg();
					double util = maxLoad > 0
							? Math.round((weight / maxLoad) * 1000.0) / 10.0
							: 100.0;
					double remaining = Math.max(0.0, Math.round((maxLoad - weight) * 100.0) / 100.0);
					boolean expiredDocs = (v.getInsuranceExpiryDate() != null && !v.getInsuranceExpiryDate().isAfter(today))
							|| (v.getFitnessCertificateExpiryDate() != null && !v.getFitnessCertificateExpiryDate().isAfter(today))
							|| (v.getPollutionCertificateExpiryDate() != null && !v.getPollutionCertificateExpiryDate().isAfter(today));
					return new VehicleFitDto(
							v.getId(),
							v.getRegistrationNumber(),
							v.getVehicleType().name(),
							v.getBrand(),
							v.getModel(),
							v.getManufacturingYear(),
							v.getFuelType(),
							maxLoad,
							remaining,
							util,
							weight <= maxLoad,
							expiredDocs);
				})
				.sorted(Comparator.comparing(VehicleFitDto::fitsCluster).reversed()
						.thenComparing(VehicleFitDto::hasExpiredDocuments)
						.thenComparingDouble(VehicleFitDto::maxLoadCapacityKg))
				.toList();
	}

	@Override
	public List<EligibleDriverDto> getEligibleDriversForCluster(Long clusterId) {
		if (!clusterRepository.existsById(clusterId)) {
			throw new NoSuchElementException("Cluster not found: " + clusterId);
		}
		return driverRepository.findByApprovalStatusOrderByCreatedAtDesc("APPROVED").stream()
				.filter(d -> d.getUser().isEnabled() && "ACTIVE".equalsIgnoreCase(d.getUser().getAccountStatus()))
				.map(d -> {
					boolean busy = !assignmentRepository.findByDriverIdAndStatusIn(d.getId(), ACTIVE_ASSIGNMENT_STATUSES).isEmpty();
					return new EligibleDriverDto(
							d.getId(), d.getUser().getUsername(), resolveDriverName(d),
							d.getLicenseNumber(), d.getStatus(), busy);
				})
				.toList();
	}

	@Override
	public ClusterCapacityResponse getClusterCapacity(Long clusterId) {
		ClusterEntity cluster = clusterRepository.findById(clusterId)
				.orElseThrow(() -> new NoSuchElementException("Cluster not found: " + clusterId));
		return new ClusterCapacityResponse(
				cluster.getId(), cluster.getClusterCode(), cluster.getParcelCount(),
				cluster.getTotalWeightKg(), getSuitableVehiclesForCluster(clusterId));
	}

	@Override
	@Transactional
	public Cluster updateClusterStatus(Long clusterId, String status, String actorUsername) {
		ClusterEntity cluster = clusterRepository.findById(clusterId)
				.orElseThrow(() -> new NoSuchElementException("Cluster not found: " + clusterId));
		String normalized = status.trim().toUpperCase();
		cluster.setStatus(normalized);
		ClusterEntity saved = clusterRepository.save(cluster);
		audit(actorUsername, "CLUSTER_STATUS_" + normalized, "CLUSTER", saved.getId(),
				"Cluster " + saved.getClusterCode() + " status updated to " + normalized);
		return toClusterDto(saved);
	}

	// ==================== ASSIGNMENTS & CAPACITY ====================

	@Override
	@Transactional
	public Assignment createAssignment(CreateAssignmentRequest request, String actorUsername) {
		if (request.driverId() == null || request.vehicleId() == null) {
			throw new IllegalArgumentException("Driver ID and Vehicle ID are required");
		}
		Driver driver = driverRepository.findById(request.driverId())
				.orElseThrow(() -> new NoSuchElementException("Driver not found: " + request.driverId()));
		Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
				.orElseThrow(() -> new NoSuchElementException("Vehicle not found: " + request.vehicleId()));

		validateDriverForInitialDispatch(driver);
		validateVehicleForInitialDispatch(vehicle);

		ClusterEntity cluster = null;
		List<Parcel> parcels;
		if (request.clusterId() != null) {
			cluster = clusterRepository.findById(request.clusterId())
					.orElseThrow(() -> new NoSuchElementException("Cluster not found: " + request.clusterId()));
			if (!assignmentRepository.findByClusterIdAndStatusIn(cluster.getId(), ACTIVE_ASSIGNMENT_STATUSES).isEmpty()) {
				throw new IllegalStateException("Cluster " + cluster.getClusterCode() + " already has an active assignment");
			}
			parcels = clusterParcelRepository.findByClusterId(cluster.getId()).stream()
					.map(ClusterParcelEntity::getParcel)
					.filter(p -> p.getStatus() == ParcelStatus.CREATED && p.getCurrentAssignmentId() == null)
					.toList();
		} else if (request.parcelIds() != null && !request.parcelIds().isEmpty()) {
			parcels = parcelRepository.findAllById(request.parcelIds());
			if (parcels.size() != request.parcelIds().size()) {
				throw new NoSuchElementException("One or more parcel IDs were not found");
			}
			for (Parcel p : parcels) {
				if (p.getStatus() != ParcelStatus.CREATED || p.getCurrentAssignmentId() != null) {
					throw new IllegalStateException("Parcel " + p.getTrackingNumber() + " is not eligible for initial assignment");
				}
			}
		} else {
			throw new IllegalArgumentException("Either clusterId or parcelIds must be provided");
		}

		if (parcels.isEmpty()) {
			throw new IllegalStateException("No eligible unassigned parcels available for assignment");
		}

		double totalWeight = parcels.stream().mapToDouble(p -> p.getWeightKg().doubleValue()).sum();
		if (totalWeight > vehicle.getMaxLoadCapacityKg()) {
			throw new IllegalStateException("Total parcel weight (" + totalWeight + " kg) exceeds vehicle capacity ("
					+ vehicle.getMaxLoadCapacityKg() + " kg)");
		}

		double utilization = Math.round((totalWeight / vehicle.getMaxLoadCapacityKg()) * 1000.0) / 10.0;
		AssignmentEntity entity = new AssignmentEntity();
		entity.setAssignmentCode(generateAssignmentCode());
		entity.setCluster(cluster);
		entity.setDriver(driver);
		entity.setVehicle(vehicle);
		entity.setStatus("ASSIGNED");
		entity.setTotalWeightKg(Math.round(totalWeight * 100.0) / 100.0);
		entity.setAssignedParcelsCount(parcels.size());
		entity.setCapacityUtilizationPercentage(utilization);
		entity.setAssignedAt(LocalDateTime.now());
		AssignmentEntity saved = assignmentRepository.save(entity);

		// Reserve vehicle & driver
		vehicle.setStatus(VehicleStatus.IN_USE);
		vehicleRepository.save(vehicle);
		driver.setStatus("BUSY");
		driverRepository.save(driver);

		if (cluster != null) {
			cluster.setStatus("ASSIGNED");
			clusterRepository.save(cluster);
		}

		Long actorId = resolveUserIdOrZero(actorUsername);
		for (Parcel p : parcels) {
			assignmentParcelRepository.save(new AssignmentParcelEntity(saved, p));
			p.setCurrentAssignmentId(saved.getId());
			p.setCurrentDriverId(driver.getId());
			parcelRepository.save(p);
			parcelTrackingService.recordEvent(
					p.getId(), "PARCEL_ASSIGNED", ParcelStatus.ASSIGNED,
					"Assigned to driver " + resolveDriverName(driver) + " (" + vehicle.getRegistrationNumber() + ")",
					p.getDeliveryAddress().getCity(),
					"DISPATCH", actorId, actorUsername,
					saved.getId(), driver.getId(), null, null,
					"ASG-" + saved.getId() + "-P-" + p.getId());
		}

		audit(actorUsername, "ASSIGNMENT_CREATED", "ASSIGNMENT", saved.getId(),
				"Created " + saved.getAssignmentCode() + " with " + parcels.size() + " parcels (" + utilization + "% load)");
		return toAssignmentDto(saved);
	}

	@Override
	@Transactional
	public List<Assignment> autoAssignClusters(String actorUsername) {
		List<ClusterEntity> unassignedClusters = clusterRepository.findByStatusInOrderByCreatedAtDesc(List.of("ACTIVE", "PENDING"));
		List<Assignment> created = new ArrayList<>();

		for (ClusterEntity cluster : unassignedClusters) {
			if (!assignmentRepository.findByClusterIdAndStatusIn(cluster.getId(), ACTIVE_ASSIGNMENT_STATUSES).isEmpty()) {
				continue;
			}
			List<Parcel> eligibleParcels = clusterParcelRepository.findByClusterId(cluster.getId()).stream()
					.map(ClusterParcelEntity::getParcel)
					.filter(p -> p.getStatus() == ParcelStatus.CREATED && p.getCurrentAssignmentId() == null)
					.toList();
			if (eligibleParcels.isEmpty()) {
				continue;
			}
			double clusterWeight = eligibleParcels.stream()
					.mapToDouble(p -> p.getWeightKg().doubleValue())
					.sum();

			Optional<Vehicle> bestVehicle = vehicleRepository.findByStatus(VehicleStatus.AVAILABLE).stream()
					.filter(v -> v.getMaxLoadCapacityKg() >= clusterWeight)
					.filter(v -> assignmentRepository.findByVehicleIdAndStatusIn(v.getId(), ACTIVE_ASSIGNMENT_STATUSES).isEmpty())
					.min(Comparator.comparingDouble(Vehicle::getMaxLoadCapacityKg));

			Optional<Driver> bestDriver = driverRepository
					.findByApprovalStatusAndStatusAndUserEnabledTrue("APPROVED", "AVAILABLE").stream()
					.filter(d -> "ACTIVE".equalsIgnoreCase(d.getUser().getAccountStatus()))
					.filter(d -> assignmentRepository.findByDriverIdAndStatusIn(d.getId(), ACTIVE_ASSIGNMENT_STATUSES).isEmpty())
					.findFirst();

			if (bestVehicle.isPresent() && bestDriver.isPresent()) {
				created.add(createAssignment(
						new CreateAssignmentRequest(cluster.getId(), bestDriver.get().getId(), bestVehicle.get().getId(), null),
						actorUsername));
			}
		}
		return created;
	}

	@Override
	public List<Assignment> getAllAssignments() {
		return assignmentRepository.findAllByOrderByCreatedAtDesc().stream().map(this::toAssignmentDto).toList();
	}

	@Override
	public List<Assignment> getAssignmentsForDriver(String driverUsername) {
		Driver driver = driverRepository.findByUserUsernameIgnoreCase(driverUsername)
				.orElseThrow(() -> new NoSuchElementException("Driver not found"));
		return assignmentRepository.findByDriverIdOrderByCreatedAtDesc(driver.getId()).stream()
				.map(this::toAssignmentDto).toList();
	}

	@Override
	public Assignment getAssignmentById(Long id) {
		return assignmentRepository.findById(id).map(this::toAssignmentDto).orElse(null);
	}

	@Override
	public List<ParcelSummaryResponse> getAssignmentParcels(Long assignmentId) {
		if (!assignmentRepository.existsById(assignmentId)) {
			throw new NoSuchElementException("Assignment not found: " + assignmentId);
		}
		return assignmentParcelRepository.findByAssignmentIdAndActiveTrue(assignmentId).stream()
				.map(ap -> parcelService.toSummaryDto(ap.getParcel()))
				.toList();
	}

	@Override
	@Transactional
	public Assignment updateAssignmentStatus(Long assignmentId, String nextStatus, String reason, String actorUsername) {
		AssignmentEntity entity = assignmentRepository.findById(assignmentId)
				.orElseThrow(() -> new NoSuchElementException("Assignment not found: " + assignmentId));
		String target = nextStatus.trim().toUpperCase();
		String current = entity.getStatus();

		if (!isValidAssignmentTransition(current, target)) {
			throw new IllegalStateException("Invalid assignment status transition from " + current + " to " + target);
		}

		entity.setStatus(target);
		if ("DISPATCHED".equals(target)) {
			entity.setDispatchedAt(LocalDateTime.now());
			entity.getVehicle().setStatus(VehicleStatus.IN_USE);
			vehicleRepository.save(entity.getVehicle());
			if (entity.getCluster() != null) {
				entity.getCluster().setStatus("DISPATCHED");
				clusterRepository.save(entity.getCluster());
			}
			routeRepository.findFirstByAssignmentIdAndStatusNotOrderByVersionNumberDesc(assignmentId, "SUPERSEDED")
					.ifPresent(r -> {
						r.setStatus("ACTIVE");
						routeRepository.save(r);
					});
		} else if ("COMPLETED".equals(target)) {
			entity.setCompletedAt(LocalDateTime.now());
			releaseDriverAndVehicle(entity);
			routeRepository.findFirstByAssignmentIdAndStatusNotOrderByVersionNumberDesc(assignmentId, "SUPERSEDED")
					.ifPresent(r -> {
						r.setStatus("COMPLETED");
						routeRepository.save(r);
					});
		}

		AssignmentEntity saved = assignmentRepository.save(entity);
		audit(actorUsername, "ASSIGNMENT_STATUS_" + target, "ASSIGNMENT", saved.getId(),
				reason != null ? reason : ("Assignment status transitioned " + current + " -> " + target));
		return toAssignmentDto(saved);
	}

	@Override
	@Transactional
	public Assignment cancelAssignment(Long assignmentId, String reason, String actorUsername) {
		AssignmentEntity entity = assignmentRepository.findById(assignmentId)
				.orElseThrow(() -> new NoSuchElementException("Assignment not found: " + assignmentId));
		if ("COMPLETED".equals(entity.getStatus()) || "CANCELLED".equals(entity.getStatus())) {
			throw new IllegalStateException("Cannot cancel assignment in status " + entity.getStatus());
		}

		entity.setStatus("CANCELLED");
		assignmentRepository.save(entity);
		releaseDriverAndVehicle(entity);

		if (entity.getCluster() != null) {
			entity.getCluster().setStatus("ACTIVE");
			clusterRepository.save(entity.getCluster());
		}

		routeRepository.findFirstByAssignmentIdAndStatusNotOrderByVersionNumberDesc(assignmentId, "SUPERSEDED")
				.ifPresent(r -> {
					r.setStatus("CANCELLED");
					routeRepository.save(r);
				});

		Long actorId = resolveUserIdOrZero(actorUsername);
		for (AssignmentParcelEntity ap : assignmentParcelRepository.findByAssignmentIdAndActiveTrue(assignmentId)) {
			ap.setActive(false);
			assignmentParcelRepository.save(ap);
			Parcel p = ap.getParcel();
			if (p.getStatus() != ParcelStatus.DELIVERED && p.getStatus() != ParcelStatus.CANCELLED) {
				p.setCurrentAssignmentId(null);
				p.setCurrentDriverId(null);
				parcelRepository.save(p);
				parcelTrackingService.recordEvent(
						p.getId(), "DISPATCH_CANCELLED", ParcelStatus.CREATED,
						"Dispatch assignment " + entity.getAssignmentCode() + " cancelled; parcel returned to ready queue",
						p.getDeliveryAddress().getCity(), "DISPATCH", actorId, actorUsername,
						entity.getId(), null, null, null, null);
			}
		}

		audit(actorUsername, "ASSIGNMENT_CANCELLED", "ASSIGNMENT", entity.getId(),
				reason != null ? reason : "Assignment cancelled");
		return toAssignmentDto(entity);
	}

	@Override
	@Transactional
	public Assignment reassignAssignment(Long assignmentId, ReassignAssignmentRequest request, String actorUsername) {
		AssignmentEntity entity = assignmentRepository.findById(assignmentId)
				.orElseThrow(() -> new NoSuchElementException("Assignment not found: " + assignmentId));
		if ("COMPLETED".equals(entity.getStatus()) || "CANCELLED".equals(entity.getStatus())) {
			throw new IllegalStateException("Cannot reassign a completed or cancelled assignment");
		}
		Driver prevDriver = entity.getDriver();
		Vehicle prevVehicle = entity.getVehicle();

		if (request.newDriverId() != null && !request.newDriverId().equals(prevDriver.getId())) {
			Driver nextDriver = driverRepository.findById(request.newDriverId())
					.orElseThrow(() -> new NoSuchElementException("Driver not found"));
			validateDriverForInitialDispatch(nextDriver);
			prevDriver.setStatus("AVAILABLE");
			driverRepository.save(prevDriver);
			nextDriver.setStatus("BUSY");
			driverRepository.save(nextDriver);
			entity.setDriver(nextDriver);
		}
		if (request.newVehicleId() != null && !request.newVehicleId().equals(prevVehicle.getId())) {
			Vehicle nextVehicle = vehicleRepository.findById(request.newVehicleId())
					.orElseThrow(() -> new NoSuchElementException("Vehicle not found"));
			validateVehicleForInitialDispatch(nextVehicle);
			if (entity.getTotalWeightKg() > nextVehicle.getMaxLoadCapacityKg()) {
				throw new IllegalStateException("Replacement vehicle capacity is insufficient");
			}
			prevVehicle.setStatus(VehicleStatus.AVAILABLE);
			vehicleRepository.save(prevVehicle);
			nextVehicle.setStatus(VehicleStatus.IN_USE);
			vehicleRepository.save(nextVehicle);
			entity.setVehicle(nextVehicle);
			entity.setCapacityUtilizationPercentage(
					Math.round((entity.getTotalWeightKg() / nextVehicle.getMaxLoadCapacityKg()) * 1000.0) / 10.0);
		}

		AssignmentEntity saved = assignmentRepository.save(entity);
		for (AssignmentParcelEntity ap : assignmentParcelRepository.findByAssignmentIdAndActiveTrue(saved.getId())) {
			Parcel p = ap.getParcel();
			p.setCurrentDriverId(saved.getDriver().getId());
			parcelRepository.save(p);
		}

		audit(actorUsername, "ASSIGNMENT_REASSIGNED", "ASSIGNMENT", saved.getId(),
				request.reason() != null ? request.reason() : "Admin reassigned driver/vehicle");
		return toAssignmentDto(saved);
	}

	@Override
	public CapacityCheckResponse checkVehicleCapacity(CapacityCheckRequest request) {
		Vehicle vehicle = vehicleRepository.findById(request.getVehicleId())
				.orElseThrow(() -> new NoSuchElementException("Vehicle not found: " + request.getVehicleId()));
		double currentWeight = assignmentRepository.findByVehicleIdAndStatusIn(vehicle.getId(), ACTIVE_ASSIGNMENT_STATUSES)
				.stream().mapToDouble(AssignmentEntity::getTotalWeightKg).sum();
		double maxWeight = vehicle.getMaxLoadCapacityKg();
		double projectedWeight = currentWeight + request.getAddedWeightKg();
		double weightPct = maxWeight > 0 ? Math.min(100.0, Math.round((projectedWeight / maxWeight * 100.0) * 10.0) / 10.0) : 100.0;

		double maxVol = Math.max(5.0, Math.round((maxWeight / 80.0) * 10.0) / 10.0);
		double currentVol = Math.round((currentWeight / 80.0) * 10.0) / 10.0;
		double projectedVol = currentVol + request.getAddedVolumeM3();
		double volPct = Math.min(100.0, Math.round((projectedVol / maxVol * 100.0) * 10.0) / 10.0);

		boolean available = vehicle.getStatus() == VehicleStatus.AVAILABLE || currentWeight > 0;
		boolean valid = available && projectedWeight <= maxWeight;
		String msg = valid
				? "Capacity check passed (" + weightPct + "% payload utilization)."
				: "Capacity check failed! Projected weight (" + projectedWeight + " kg) exceeds max (" + maxWeight + " kg).";

		return new CapacityCheckResponse(valid, currentWeight, maxWeight, projectedWeight, weightPct,
				currentVol, maxVol, projectedVol, volPct, msg);
	}

	// ==================== ROUTE OPTIMIZATION & STOPS ====================

	@Override
	@Transactional
	public RouteOptimizationResult optimizeRouteForAssignment(Long assignmentId, String actorUsername) {
		AssignmentEntity assignment = assignmentRepository.findById(assignmentId)
				.orElseThrow(() -> new NoSuchElementException("Assignment not found: " + assignmentId));
		if ("CANCELLED".equals(assignment.getStatus())) {
			throw new IllegalStateException("Cannot generate route for a cancelled assignment");
		}
		List<Parcel> activeParcels = assignmentParcelRepository.findByAssignmentIdAndActiveTrue(assignmentId).stream()
				.map(AssignmentParcelEntity::getParcel)
				.filter(p -> p.getStatus() != ParcelStatus.CANCELLED && p.getStatus() != ParcelStatus.DELIVERED)
				.toList();

		if (activeParcels.isEmpty()) {
			throw new IllegalStateException("Assignment has no active undelivered parcels to route");
		}

		List<Parcel> geocoded = activeParcels.stream()
				.filter(p -> p.getDeliveryAddress().getLatitude() != null && p.getDeliveryAddress().getLongitude() != null)
				.toList();
		if (geocoded.size() != activeParcels.size()) {
			throw new IllegalStateException("Cannot optimize route while some assigned parcels lack latitude/longitude coordinates");
		}

		// Supersede previous active/planned route versions
		List<RouteEntity> prevRoutes = routeRepository.findByAssignmentIdOrderByVersionNumberDesc(assignmentId);
		int nextVersion = prevRoutes.isEmpty() ? 1 : prevRoutes.get(0).getVersionNumber() + 1;
		for (RouteEntity pr : prevRoutes) {
			if (!"SUPERSEDED".equals(pr.getStatus())) {
				pr.setStatus("SUPERSEDED");
				routeRepository.save(pr);
			}
		}

		double startLat = assignment.getCluster() != null
				? assignment.getCluster().getCenterLatitude()
				: geocoded.get(0).getDeliveryAddress().getLatitude();
		double startLon = assignment.getCluster() != null
				? assignment.getCluster().getCenterLongitude()
				: geocoded.get(0).getDeliveryAddress().getLongitude();

		List<GeoUtils.GeoPoint> baselinePoints = geocoded.stream()
				.map(p -> new GeoUtils.GeoPoint(p.getId(), p.getDeliveryAddress().getLatitude(), p.getDeliveryAddress().getLongitude()))
				.toList();
		double baselineDist = GeoUtils.totalRouteDistanceKm(startLat, startLon, baselinePoints);

		List<GeoUtils.GeoPoint> optimizedPoints = GeoUtils.optimizeNearestNeighborAnd2Opt(startLat, startLon, baselinePoints);
		double optimizedDist = GeoUtils.totalRouteDistanceKm(startLat, startLon, optimizedPoints);
		double savedDist = Math.max(0.0, Math.round((baselineDist - optimizedDist) * 100.0) / 100.0);
		double pctSaved = baselineDist > 0 ? Math.round((savedDist / baselineDist) * 1000.0) / 10.0 : 0.0;

		int baselineDuration = estimateDurationMinutes(baselineDist, optimizedPoints.size());
		int optimizedDuration = estimateDurationMinutes(optimizedDist, optimizedPoints.size());

		RouteEntity route = new RouteEntity();
		route.setRouteCode("RT-" + assignment.getAssignmentCode().replace("ASG-", "") + "-V" + nextVersion);
		route.setVersionNumber(nextVersion);
		route.setAssignment(assignment);
		route.setStartingLatitude(startLat);
		route.setStartingLongitude(startLon);
		route.setTotalDistanceKm(optimizedDist);
		route.setBaselineDistanceKm(baselineDist);
		route.setEstimatedDurationMinutes(optimizedDuration);
		route.setStatus("DISPATCHED".equals(assignment.getStatus()) || "IN_PROGRESS".equals(assignment.getStatus())
				? "ACTIVE" : "PLANNED");
		route.setOptimized(true);
		route.setOptimizationAlgorithm("Nearest Neighbor + 2-Opt (Haversine Straight-Line Estimate)");
		route.setDistanceNote("Straight-line Haversine estimate at avg " + averageSpeedKmh + " km/h; not road-network distance");
		RouteEntity savedRoute = routeRepository.save(route);

		Map<Long, Parcel> parcelMap = geocoded.stream().collect(Collectors.toMap(Parcel::getId, p -> p));
		List<RouteStop> stopDtos = new ArrayList<>();
		double cumulativeKm = 0.0;
		double prevLat = startLat;
		double prevLon = startLon;
		LocalDateTime etaCursor = LocalDateTime.now();

		for (int i = 0; i < optimizedPoints.size(); i++) {
			GeoUtils.GeoPoint pt = optimizedPoints.get(i);
			Parcel p = parcelMap.get(pt.id());
			cumulativeKm += GeoUtils.haversineKm(prevLat, prevLon, pt.lat(), pt.lon());
			long travelMins = Math.round((cumulativeKm / Math.max(10.0, averageSpeedKmh)) * 60.0) + (i * 4L);
			LocalDateTime stopEta = etaCursor.plusMinutes(travelMins);

			RouteStopEntity stop = new RouteStopEntity();
			stop.setRoute(savedRoute);
			stop.setParcel(p);
			stop.setStopOrder(i + 1);
			stop.setLatitude(pt.lat());
			stop.setLongitude(pt.lon());
			stop.setEstimatedArrival(stopEta.format(DateTimeFormatter.ofPattern("hh:mm a")));
			stop.setStatus("PENDING");
			RouteStopEntity savedStop = routeStopRepository.save(stop);
			stopDtos.add(toRouteStopDto(savedStop));
			prevLat = pt.lat();
			prevLon = pt.lon();
		}

		if ("ASSIGNED".equals(assignment.getStatus()) || "PENDING".equals(assignment.getStatus())) {
			assignment.setStatus("ROUTE_GENERATED");
			assignmentRepository.save(assignment);
		}

		audit(actorUsername, "ROUTE_OPTIMIZED", "ROUTE", savedRoute.getId(),
				"Generated " + savedRoute.getRouteCode() + " (" + stopDtos.size() + " stops, " + optimizedDist + " km Haversine)");

		return new RouteOptimizationResult(
				savedRoute.getId(), savedRoute.getRouteCode(), baselineDist, optimizedDist, savedDist,
				baselineDuration, optimizedDuration, Math.max(0, baselineDuration - optimizedDuration),
				pctSaved, stopDtos, savedRoute.getOptimizationAlgorithm());
	}

	@Override
	@Transactional
	public RouteOptimizationResult optimizeRoute(Long routeId) {
		RouteEntity route = routeRepository.findById(routeId)
				.orElseThrow(() -> new NoSuchElementException("Route not found: " + routeId));
		return optimizeRouteForAssignment(route.getAssignment().getId(), "SYSTEM");
	}

	@Override
	@Transactional
	public RouteOptimizationResult reoptimizeRoute(Long routeId, String actorUsername) {
		RouteEntity route = routeRepository.findById(routeId)
				.orElseThrow(() -> new NoSuchElementException("Route not found: " + routeId));
		return optimizeRouteForAssignment(route.getAssignment().getId(), actorUsername);
	}

	@Override
	public List<Route> getAllRoutes() {
		return routeRepository.findByStatusNotOrderByCreatedAtDesc("SUPERSEDED").stream()
				.map(this::toRouteDto)
				.toList();
	}

	@Override
	public List<Route> getRoutesForDriver(String driverUsername) {
		Driver driver = driverRepository.findByUserUsernameIgnoreCase(driverUsername)
				.orElseThrow(() -> new NoSuchElementException("Driver not found"));
		return routeRepository.findByStatusNotOrderByCreatedAtDesc("SUPERSEDED").stream()
				.filter(r -> r.getAssignment().getDriver().getId().equals(driver.getId()))
				.map(this::toRouteDto)
				.toList();
	}

	@Override
	public Route getRouteById(Long id) {
		return routeRepository.findById(id).map(this::toRouteDto).orElse(null);
	}

	@Override
	public List<RouteHistoryDto> getRouteHistory(Long assignmentId) {
		return routeRepository.findByAssignmentIdOrderByVersionNumberDesc(assignmentId).stream()
				.map(r -> new RouteHistoryDto(
						r.getId(), r.getRouteCode(), r.getVersionNumber(), r.getStatus(),
						r.getTotalDistanceKm(), r.getBaselineDistanceKm(), r.getEstimatedDurationMinutes(),
						r.getOptimizationAlgorithm(), r.getDistanceNote(), r.getCreatedAt()))
				.toList();
	}

	@Override
	public List<RouteStop> getRouteStops(Long routeId) {
		if (!routeRepository.existsById(routeId)) {
			throw new NoSuchElementException("Route not found: " + routeId);
		}
		return routeStopRepository.findByRouteIdOrderByStopOrderAsc(routeId).stream()
				.map(this::toRouteStopDto).toList();
	}

	@Override
	@Transactional
	public RouteStop updateRouteStopStatus(Long stopId, String nextStatus, String actorUsername, boolean isAdmin) {
		RouteStopEntity stop = routeStopRepository.findById(stopId)
				.orElseThrow(() -> new NoSuchElementException("Route stop not found: " + stopId));
		if (!isAdmin) {
			String assignedUsername = stop.getRoute().getAssignment().getDriver().getUser().getUsername();
			if (!assignedUsername.equalsIgnoreCase(actorUsername)) {
				throw new org.springframework.security.access.AccessDeniedException("Cannot update another driver's stop");
			}
		}
		String target = nextStatus.trim().toUpperCase();
		if (!List.of("PENDING", "ARRIVED", "COMPLETED", "FAILED", "SKIPPED").contains(target)) {
			throw new IllegalArgumentException("Invalid stop status: " + target);
		}
		stop.setStatus(target);
		if ("ARRIVED".equals(target) && stop.getActualArrivalAt() == null) {
			stop.setActualArrivalAt(LocalDateTime.now());
		}
		if ("COMPLETED".equals(target) && stop.getCompletedAt() == null) {
			stop.setCompletedAt(LocalDateTime.now());
		}
		return toRouteStopDto(routeStopRepository.save(stop));
	}

	@Override
	public RouteProgressResponse getRouteProgress(Long routeId) {
		RouteEntity route = routeRepository.findById(routeId)
				.orElseThrow(() -> new NoSuchElementException("Route not found: " + routeId));
		List<RouteStopEntity> stops = routeStopRepository.findByRouteIdOrderByStopOrderAsc(routeId);
		int total = stops.size();
		int completed = (int) stops.stream().filter(s -> "COMPLETED".equals(s.getStatus())).count();
		int failed = (int) stops.stream().filter(s -> "FAILED".equals(s.getStatus())).count();
		int pending = total - completed - failed;
		double pct = total == 0 ? 0.0 : Math.round((completed * 1000.0) / total) / 10.0;
		return new RouteProgressResponse(route.getId(), route.getRouteCode(), total, completed, failed, pending, pct, route.getStatus());
	}

	// ==================== DISPATCH PLANNING ====================

	@Override
	@Transactional
	public DispatchPlanResponse generateDispatchPlan(DispatchPlanRequest request, String actorUsername) {
		Double eps = request != null ? request.epsKm() : null;
		Integer minPts = request != null ? request.minPts() : null;
		ClusterGenerationResult clustering = generateClusters(eps, minPts, actorUsername);

		List<Assignment> createdAssignments = new ArrayList<>();
		List<Route> generatedRoutes = new ArrayList<>();
		if (request != null && request.autoAssign()) {
			createdAssignments = autoAssignClusters(actorUsername);
			for (Assignment asg : createdAssignments) {
				RouteOptimizationResult opt = optimizeRouteForAssignment(asg.getId(), actorUsername);
				generatedRoutes.add(getRouteById(opt.getRouteId()));
			}
		}

		return new DispatchPlanResponse(
				clustering,
				createdAssignments,
				generatedRoutes,
				"Clustered " + clustering.parcelsClustered() + " parcels; created "
						+ createdAssignments.size() + " assignment(s) and " + generatedRoutes.size() + " route(s).");
	}

	@Override
	@Transactional
	public Assignment confirmDispatch(Long assignmentId, String actorUsername) {
		AssignmentEntity entity = assignmentRepository.findById(assignmentId)
				.orElseThrow(() -> new NoSuchElementException("Assignment not found: " + assignmentId));

		if ("ASSIGNED".equals(entity.getStatus())) {
			optimizeRouteForAssignment(assignmentId, actorUsername);
			entity = assignmentRepository.findById(assignmentId).orElseThrow();
		}
		if (!"ROUTE_GENERATED".equals(entity.getStatus()) && !"PENDING".equals(entity.getStatus())) {
			throw new IllegalStateException("Assignment cannot be confirmed in status " + entity.getStatus());
		}

		Assignment result = updateAssignmentStatus(assignmentId, "DISPATCHED", "Dispatch confirmed by admin", actorUsername);
		Long actorId = resolveUserIdOrZero(actorUsername);
		for (AssignmentParcelEntity ap : assignmentParcelRepository.findByAssignmentIdAndActiveTrue(assignmentId)) {
			Parcel p = ap.getParcel();
			if (p.getStatus() == ParcelStatus.ASSIGNED || p.getStatus() == ParcelStatus.CREATED) {
				parcelTrackingService.recordEvent(
						p.getId(), "DISPATCH_CONFIRMED", ParcelStatus.IN_TRANSIT,
						"Dispatched on route with driver " + resolveDriverName(entity.getDriver()),
						p.getDeliveryAddress().getCity(), "DISPATCH",
						actorId, actorUsername, entity.getId(), entity.getDriver().getId(), null, null,
						"CONF-" + entity.getId() + "-P-" + p.getId());
			}
		}
		return result;
	}

	// ==================== DISRUPTION RECOVERY SUPPORT (M3 -> M4) ====================

	@Override
	public ReplacementRecommendationResponse recommendReplacements(Long originalAssignmentId, List<Long> affectedParcelIds) {
		AssignmentEntity orig = assignmentRepository.findById(originalAssignmentId)
				.orElseThrow(() -> new NoSuchElementException("Assignment not found: " + originalAssignmentId));

		List<Parcel> remaining = resolveAffectedUndeliveredParcels(orig, affectedParcelIds);
		if (remaining.isEmpty()) {
			return new ReplacementRecommendationResponse(
					orig.getId(), orig.getAssignmentCode(), 0, 0.0,
					List.of(), List.of(), "No undelivered parcels require reassignment.");
		}

		double remainingWeight = Math.round(remaining.stream().mapToDouble(p -> p.getWeightKg().doubleValue()).sum() * 100.0) / 100.0;
		double centroidLat = remaining.stream()
				.filter(p -> p.getDeliveryAddress().getLatitude() != null)
				.mapToDouble(p -> p.getDeliveryAddress().getLatitude()).average().orElse(0.0);
		double centroidLon = remaining.stream()
				.filter(p -> p.getDeliveryAddress().getLongitude() != null)
				.mapToDouble(p -> p.getDeliveryAddress().getLongitude()).average().orElse(0.0);

		List<ReplacementCandidateDto> candidates = new ArrayList<>();

		// 1. Dedicated AVAILABLE vehicles + eligible AVAILABLE drivers
		List<Driver> availableDrivers = driverRepository.findByApprovalStatusAndStatusAndUserEnabledTrue("APPROVED", "AVAILABLE")
				.stream()
				.filter(d -> !d.getId().equals(orig.getDriver().getId()))
				.filter(d -> "ACTIVE".equalsIgnoreCase(d.getUser().getAccountStatus()))
				.filter(d -> assignmentRepository.findByDriverIdAndStatusIn(d.getId(), ACTIVE_ASSIGNMENT_STATUSES).isEmpty())
				.toList();

		List<Vehicle> availableVehicles = vehicleRepository.findByStatus(VehicleStatus.AVAILABLE).stream()
				.filter(v -> !v.getId().equals(orig.getVehicle().getId()))
				.filter(v -> assignmentRepository.findByVehicleIdAndStatusIn(v.getId(), ACTIVE_ASSIGNMENT_STATUSES).isEmpty())
				.toList();

		for (Driver d : availableDrivers) {
			for (Vehicle v : availableVehicles) {
				double cap = v.getMaxLoadCapacityKg();
				if (cap <= 0) continue;
				int fitCount = countParcelsFittingWeight(remaining, cap);
				if (fitCount == 0) continue;
				boolean fitsAll = remainingWeight <= cap;
				double util = Math.min(100.0, Math.round((Math.min(remainingWeight, cap) / cap) * 1000.0) / 10.0);
				int score = (fitsAll ? 80 : 45) + (int) Math.round(Math.min(20.0, util / 5.0));

				candidates.add(new ReplacementCandidateDto(
						"DEDICATED_AVAILABLE",
						d.getId(), resolveDriverName(d), d.getStatus(),
						v.getId(), v.getRegistrationNumber(), v.getVehicleType().name(),
						cap, cap, util, null, null, 0.0, score, fitsAll, fitCount,
						(fitsAll ? "Dedicated available driver & vehicle fits all " + remaining.size() + " parcels"
								: "Dedicated available vehicle fits " + fitCount + "/" + remaining.size() + " parcels")
								+ " (" + util + "% capacity utilization)."));
			}
		}

		// 2. Existing healthy IN_USE active-route vehicles with spare capacity (RouteIQ core innovation)
		List<AssignmentEntity> activeHostAssignments = assignmentRepository
				.findByStatusInOrderByCreatedAtDesc(List.of("DISPATCHED", "IN_PROGRESS", "ROUTE_GENERATED")).stream()
				.filter(a -> !a.getId().equals(orig.getId()))
				.filter(a -> !a.getDriver().getId().equals(orig.getDriver().getId()))
				.filter(a -> a.getDriver().isApproved() && a.getDriver().getUser().isEnabled())
				.toList();

		for (AssignmentEntity host : activeHostAssignments) {
			Vehicle hv = host.getVehicle();
			double usedKg = host.getTotalWeightKg();
			double spareKg = Math.round((hv.getMaxLoadCapacityKg() - usedKg) * 100.0) / 100.0;
			if (spareKg <= 0) continue;

			int fitCount = countParcelsFittingWeight(remaining, spareKg);
			if (fitCount == 0) continue;

			double detourKm = 0.0;
			if (centroidLat != 0.0 && centroidLon != 0.0) {
				Optional<RouteEntity> hostRoute = routeRepository
						.findFirstByAssignmentIdAndStatusNotOrderByVersionNumberDesc(host.getId(), "SUPERSEDED");
				if (hostRoute.isPresent()) {
					detourKm = Math.round(GeoUtils.haversineKm(
							hostRoute.get().getStartingLatitude(), hostRoute.get().getStartingLongitude(),
							centroidLat, centroidLon) * 10.0) / 10.0;
				}
			}
			boolean fitsAll = remainingWeight <= spareKg;
			double projectedUtil = Math.min(100.0,
					Math.round(((usedKg + Math.min(remainingWeight, spareKg)) / hv.getMaxLoadCapacityKg()) * 1000.0) / 10.0);
			int score = (fitsAll ? 85 : 55) + Math.max(0, 15 - (int) Math.round(detourKm));

			candidates.add(new ReplacementCandidateDto(
					"ACTIVE_ROUTE_SPARE_CAPACITY",
					host.getDriver().getId(), resolveDriverName(host.getDriver()), host.getDriver().getStatus(),
					hv.getId(), hv.getRegistrationNumber(), hv.getVehicleType().name(),
					hv.getMaxLoadCapacityKg(), spareKg, projectedUtil,
					host.getId(), host.getAssignmentCode(), detourKm, score, fitsAll, fitCount,
					"Active route " + host.getAssignmentCode() + " has " + spareKg + " kg spare capacity (detour ~"
							+ detourKm + " km Haversine, fits " + fitCount + "/" + remaining.size() + " parcels)."));
		}

		candidates.sort(Comparator.comparingInt(ReplacementCandidateDto::score).reversed());

		List<Long> unassignable = List.of();
		if (candidates.isEmpty()) {
			unassignable = remaining.stream().map(Parcel::getId).toList();
		} else if (!candidates.get(0).fitsAllRemaining()) {
			int bestFit = candidates.get(0).fitParcelCount();
			if (bestFit < remaining.size()) {
				unassignable = remaining.subList(bestFit, remaining.size()).stream().map(Parcel::getId).toList();
			}
		}

		String summary = candidates.isEmpty()
				? "No eligible replacement drivers or spare-capacity vehicles currently available."
				: "Found " + candidates.size() + " candidate option(s); top recommendation: " + candidates.get(0).driverName()
						+ " (" + candidates.get(0).vehiclePlate() + ").";

		return new ReplacementRecommendationResponse(
				orig.getId(), orig.getAssignmentCode(), remaining.size(), remainingWeight,
				candidates, unassignable, summary);
	}

	@Override
	@Transactional
	public ReassignmentExecutionResult executeReassignment(
			Long originalAssignmentId,
			List<Long> affectedParcelIds,
			Long targetDriverId,
			Long targetVehicleId,
			Long hostAssignmentId,
			boolean originalVehicleDamaged,
			Long incidentId,
			Long reassignmentRequestId,
			String actorUsername) {

		AssignmentEntity orig = assignmentRepository.findById(originalAssignmentId)
				.orElseThrow(() -> new NoSuchElementException("Original assignment not found: " + originalAssignmentId));
		if ("COMPLETED".equals(orig.getStatus()) || "CANCELLED".equals(orig.getStatus())) {
			throw new IllegalStateException("Original assignment is already " + orig.getStatus());
		}

		List<Parcel> targetParcels = resolveAffectedUndeliveredParcels(orig, affectedParcelIds);
		if (targetParcels.isEmpty()) {
			throw new IllegalStateException("No eligible undelivered parcels left to reassign");
		}
		double transferWeight = targetParcels.stream().mapToDouble(p -> p.getWeightKg().doubleValue()).sum();

		AssignmentEntity targetAssignment;
		Driver targetDriver;
		Vehicle targetVehicle;

		if (hostAssignmentId != null) {
			targetAssignment = assignmentRepository.findById(hostAssignmentId)
					.orElseThrow(() -> new NoSuchElementException("Host assignment not found: " + hostAssignmentId));
			if (!ACTIVE_ASSIGNMENT_STATUSES.contains(targetAssignment.getStatus())) {
				throw new IllegalStateException("Host assignment is not active: " + targetAssignment.getStatus());
			}
			targetDriver = targetAssignment.getDriver();
			targetVehicle = targetAssignment.getVehicle();
			if (!targetDriver.isApproved() || !targetDriver.getUser().isEnabled()) {
				throw new IllegalStateException("Host driver is no longer eligible");
			}
			double projected = targetAssignment.getTotalWeightKg() + transferWeight;
			if (projected > targetVehicle.getMaxLoadCapacityKg()) {
				throw new IllegalStateException("Host vehicle capacity exceeded (" + projected + " > "
						+ targetVehicle.getMaxLoadCapacityKg() + " kg)");
			}
			targetAssignment.setTotalWeightKg(Math.round(projected * 100.0) / 100.0);
			targetAssignment.setAssignedParcelsCount(targetAssignment.getAssignedParcelsCount() + targetParcels.size());
			targetAssignment.setCapacityUtilizationPercentage(
					Math.round((projected / targetVehicle.getMaxLoadCapacityKg()) * 1000.0) / 10.0);
			assignmentRepository.save(targetAssignment);
		} else {
			if (targetDriverId == null || targetVehicleId == null) {
				throw new IllegalArgumentException("Proposed driver and vehicle IDs are required");
			}
			targetDriver = driverRepository.findById(targetDriverId)
					.orElseThrow(() -> new NoSuchElementException("Replacement driver not found: " + targetDriverId));
			targetVehicle = vehicleRepository.findById(targetVehicleId)
					.orElseThrow(() -> new NoSuchElementException("Replacement vehicle not found: " + targetVehicleId));

			validateDriverForInitialDispatch(targetDriver);
			validateVehicleForInitialDispatch(targetVehicle);
			if (transferWeight > targetVehicle.getMaxLoadCapacityKg()) {
				throw new IllegalStateException("Replacement vehicle capacity (" + targetVehicle.getMaxLoadCapacityKg()
						+ " kg) cannot hold transfer weight (" + transferWeight + " kg)");
			}

			targetAssignment = new AssignmentEntity();
			targetAssignment.setAssignmentCode(generateAssignmentCode());
			targetAssignment.setCluster(orig.getCluster());
			targetAssignment.setDriver(targetDriver);
			targetAssignment.setVehicle(targetVehicle);
			targetAssignment.setStatus("DISPATCHED");
			targetAssignment.setParentAssignmentId(orig.getId());
			targetAssignment.setTotalWeightKg(Math.round(transferWeight * 100.0) / 100.0);
			targetAssignment.setAssignedParcelsCount(targetParcels.size());
			targetAssignment.setCapacityUtilizationPercentage(
					Math.round((transferWeight / targetVehicle.getMaxLoadCapacityKg()) * 1000.0) / 10.0);
			targetAssignment.setAssignedAt(LocalDateTime.now());
			targetAssignment.setDispatchedAt(LocalDateTime.now());
			targetAssignment = assignmentRepository.save(targetAssignment);

			targetVehicle.setStatus(VehicleStatus.IN_USE);
			vehicleRepository.save(targetVehicle);
			targetDriver.setStatus("BUSY");
			driverRepository.save(targetDriver);
		}

		// Move parcels from orig -> targetAssignment
		Set<Long> transferIds = targetParcels.stream().map(Parcel::getId).collect(Collectors.toSet());
		Long actorId = resolveUserIdOrZero(actorUsername);

		for (AssignmentParcelEntity ap : assignmentParcelRepository.findByAssignmentIdAndActiveTrue(orig.getId())) {
			if (transferIds.contains(ap.getParcel().getId())) {
				ap.setActive(false);
				assignmentParcelRepository.save(ap);
			}
		}

		for (Parcel p : targetParcels) {
			assignmentParcelRepository.save(new AssignmentParcelEntity(targetAssignment, p));
			p.setCurrentAssignmentId(targetAssignment.getId());
			p.setCurrentDriverId(targetDriver.getId());
			parcelRepository.save(p);

			parcelTrackingService.recordEvent(
					p.getId(),
					"REASSIGNED",
					ParcelStatus.REASSIGNED,
					"Reassigned from " + resolveDriverName(orig.getDriver()) + " to " + resolveDriverName(targetDriver)
							+ " (" + targetVehicle.getRegistrationNumber() + ")",
					p.getDeliveryAddress().getCity(),
					"REASSIGNMENT",
					actorId, actorUsername,
					targetAssignment.getId(), targetDriver.getId(), incidentId, reassignmentRequestId,
					"REASG-" + reassignmentRequestId + "-P-" + p.getId());
		}

		// Check what remains on orig
		List<AssignmentParcelEntity> remainingOnOrig = assignmentParcelRepository.findByAssignmentIdAndActiveTrue(orig.getId());
		List<Long> remainingOrigIds = remainingOnOrig.stream()
				.map(ap -> ap.getParcel().getId())
				.toList();
		boolean origClosed = remainingOnOrig.stream()
				.noneMatch(ap -> ap.getParcel().getStatus() != ParcelStatus.DELIVERED
						&& ap.getParcel().getStatus() != ParcelStatus.CANCELLED);

		if (origClosed) {
			orig.setStatus("REASSIGNED");
			orig.setCompletedAt(LocalDateTime.now());
			assignmentRepository.save(orig);

			orig.getVehicle().setStatus(originalVehicleDamaged ? VehicleStatus.MAINTENANCE : VehicleStatus.AVAILABLE);
			vehicleRepository.save(orig.getVehicle());
			orig.getDriver().setStatus("UNAVAILABLE");
			driverRepository.save(orig.getDriver());

			routeRepository.findFirstByAssignmentIdAndStatusNotOrderByVersionNumberDesc(orig.getId(), "SUPERSEDED")
					.ifPresent(r -> {
						r.setStatus("COMPLETED");
						routeRepository.save(r);
					});
		} else {
			double remWeight = remainingOnOrig.stream()
					.mapToDouble(ap -> ap.getParcel().getWeightKg().doubleValue()).sum();
			orig.setTotalWeightKg(Math.round(remWeight * 100.0) / 100.0);
			orig.setAssignedParcelsCount(remainingOnOrig.size());
			assignmentRepository.save(orig);
		}

		// Regenerate route for target assignment if all transferred parcels have coordinates
		Long updatedRouteId = null;
		boolean allGeocoded = targetParcels.stream()
				.allMatch(p -> p.getDeliveryAddress().getLatitude() != null && p.getDeliveryAddress().getLongitude() != null);
		if (allGeocoded) {
			RouteOptimizationResult routeRes = optimizeRouteForAssignment(targetAssignment.getId(), actorUsername);
			updatedRouteId = routeRes.getRouteId();
		}

		audit(actorUsername, "DISRUPTION_REASSIGNED", "ASSIGNMENT", targetAssignment.getId(),
				"Reassigned " + transferIds.size() + " parcel(s) from " + orig.getAssignmentCode()
						+ " to " + targetAssignment.getAssignmentCode());

		return new ReassignmentExecutionResult(
				targetAssignment.getId(),
				targetAssignment.getAssignmentCode(),
				targetDriver.getId(),
				resolveDriverName(targetDriver),
				targetVehicle.getId(),
				targetVehicle.getRegistrationNumber(),
				updatedRouteId,
				new ArrayList<>(transferIds),
				remainingOrigIds,
				origClosed);
	}

	// ==================== HELPERS ====================

	private List<Parcel> resolveAffectedUndeliveredParcels(AssignmentEntity orig, List<Long> affectedParcelIds) {
		List<Parcel> activeParcels = assignmentParcelRepository.findByAssignmentIdAndActiveTrue(orig.getId()).stream()
				.map(AssignmentParcelEntity::getParcel)
				.filter(p -> p.getStatus() != ParcelStatus.DELIVERED && p.getStatus() != ParcelStatus.CANCELLED)
				.toList();
		if (affectedParcelIds == null || affectedParcelIds.isEmpty()) {
			return activeParcels;
		}
		Set<Long> filter = new HashSet<>(affectedParcelIds);
		return activeParcels.stream().filter(p -> filter.contains(p.getId())).toList();
	}

	private int countParcelsFittingWeight(List<Parcel> parcels, double capacityKg) {
		double sum = 0.0;
		int count = 0;
		for (Parcel p : parcels) {
			double w = p.getWeightKg().doubleValue();
			if (sum + w <= capacityKg) {
				sum += w;
				count++;
			}
		}
		return count;
	}

	private void validateDriverForInitialDispatch(Driver driver) {
		if (!driver.isApproved()) {
			throw new IllegalStateException("Driver is not approved for dispatch");
		}
		if (!driver.getUser().isEnabled() || !"ACTIVE".equalsIgnoreCase(driver.getUser().getAccountStatus())) {
			throw new IllegalStateException("Driver account is not active");
		}
		if (!"AVAILABLE".equalsIgnoreCase(driver.getStatus())) {
			throw new IllegalStateException("Driver is currently " + driver.getStatus() + " and not AVAILABLE");
		}
		if (!assignmentRepository.findByDriverIdAndStatusIn(driver.getId(), ACTIVE_ASSIGNMENT_STATUSES).isEmpty()) {
			throw new IllegalStateException("Driver already has an active dispatch assignment");
		}
	}

	private void validateVehicleForInitialDispatch(Vehicle vehicle) {
		if (vehicle.getStatus() != VehicleStatus.AVAILABLE) {
			throw new IllegalStateException("Vehicle " + vehicle.getRegistrationNumber() + " is " + vehicle.getStatus() + ", not AVAILABLE");
		}
		if (!assignmentRepository.findByVehicleIdAndStatusIn(vehicle.getId(), ACTIVE_ASSIGNMENT_STATUSES).isEmpty()) {
			throw new IllegalStateException("Vehicle " + vehicle.getRegistrationNumber() + " already has an active assignment");
		}
	}

	private boolean isValidAssignmentTransition(String current, String next) {
		if (current.equals(next)) return true;
		return switch (current) {
			case "PENDING" -> List.of("ASSIGNED", "ROUTE_GENERATED", "DISPATCHED", "CANCELLED").contains(next);
			case "ASSIGNED" -> List.of("ROUTE_GENERATED", "DISPATCHED", "CANCELLED").contains(next);
			case "ROUTE_GENERATED" -> List.of("DISPATCHED", "CANCELLED").contains(next);
			case "DISPATCHED" -> List.of("IN_PROGRESS", "COMPLETED", "CANCELLED", "INTERRUPTED", "REASSIGNED").contains(next);
			case "IN_PROGRESS" -> List.of("COMPLETED", "INTERRUPTED", "REASSIGNED").contains(next);
			default -> false;
		};
	}

	private void releaseDriverAndVehicle(AssignmentEntity entity) {
		Vehicle v = entity.getVehicle();
		if (v.getStatus() == VehicleStatus.IN_USE) {
			v.setStatus(VehicleStatus.AVAILABLE);
			vehicleRepository.save(v);
		}
		Driver d = entity.getDriver();
		if ("BUSY".equalsIgnoreCase(d.getStatus())) {
			d.setStatus("AVAILABLE");
			driverRepository.save(d);
		}
	}

	private int estimateDurationMinutes(double distanceKm, int stopCount) {
		double travelMins = (distanceKm / Math.max(10.0, averageSpeedKmh)) * 60.0;
		return (int) Math.max(5, Math.round(travelMins) + stopCount * 4L);
	}

	private double[] resolveCityFallbackCoordinates(String city, Long parcelId) {
		if (city == null || city.isBlank()) return null;
		String key = city.trim().toLowerCase();
		double[] base = KNOWN_CITY_COORDS.get(key);
		if (base == null) {
			for (Map.Entry<String, double[]> entry : KNOWN_CITY_COORDS.entrySet()) {
				if (key.contains(entry.getKey())) {
					base = entry.getValue();
					break;
				}
			}
		}
		if (base == null) return null;
		// Tiny deterministic spread (~200-600m) so parcels in the same city stay in one cluster without overlapping on the map
		long seed = parcelId != null ? parcelId : 1L;
		double latOffset = ((seed % 7) - 3) * 0.0022;
		double lonOffset = (((seed / 7) % 7) - 3) * 0.0022;
		return new double[]{
				Math.round((base[0] + latOffset) * 100000.0) / 100000.0,
				Math.round((base[1] + lonOffset) * 100000.0) / 100000.0
		};
	}

	private String generateUniqueClusterCode(int year, long startSeq) {
		long seq = Math.max(1L, startSeq);
		while (true) {
			String code = String.format("CL-%d-%03d", year, seq);
			if (clusterRepository.findByClusterCode(code).isEmpty()) {
				return code;
			}
			seq++;
		}
	}

	private long extractCodeNumber(String code, long fallback) {
		int lastDash = code.lastIndexOf('-');
		if (lastDash >= 0 && lastDash + 1 < code.length()) {
			try {
				return Long.parseLong(code.substring(lastDash + 1));
			} catch (NumberFormatException ignored) {}
		}
		return fallback;
	}

	private String generateAssignmentCode() {
		int year = LocalDate.now().getYear();
		long seq = Math.max(1L, assignmentRepository.count() + 1);
		while (true) {
			String code = String.format("ASG-%d-%04d", year, seq);
			if (assignmentRepository.findByAssignmentCode(code).isEmpty()) {
				return code;
			}
			seq++;
		}
	}

	private String resolveDriverName(Driver driver) {
		if (driver == null || driver.getUser() == null) return "Unknown Driver";
		return driver.getUser().getDisplayName() != null ? driver.getUser().getDisplayName() : driver.getUser().getUsername();
	}

	private Long resolveUserIdOrZero(String username) {
		if (username == null) return 0L;
		return userRepository.findByUsernameIgnoreCase(username).map(User::getId).orElse(0L);
	}

	private void audit(String actorUsername, String action, String entityType, Long entityId, String details) {
		dispatchAuditRepository.save(new DispatchAuditLogEntity(actorUsername, action, entityType, entityId, details));
	}

	private Cluster toClusterDto(ClusterEntity c) {
		return new Cluster(
				c.getId(), c.getClusterCode(), c.getName(), c.getZone(), c.getParcelCount(),
				c.getCenterLatitude(), c.getCenterLongitude(), c.getRadiusMeters(),
				c.getStatus(), c.getColor(), c.getPriority());
	}

	private Assignment toAssignmentDto(AssignmentEntity a) {
		Vehicle v = a.getVehicle();
		double maxVol = Math.max(5.0, Math.round((v.getMaxLoadCapacityKg() / 80.0) * 10.0) / 10.0);
		double curVol = Math.round((a.getTotalWeightKg() / 80.0) * 10.0) / 10.0;
		return new Assignment(
				a.getId(), a.getAssignmentCode(),
				a.getDriver().getId(), resolveDriverName(a.getDriver()),
				v.getId(), v.getRegistrationNumber(), v.getVehicleType().name(),
				v.getMaxLoadCapacityKg(), a.getTotalWeightKg(), maxVol, curVol,
				a.getAssignedParcelsCount(), a.getCapacityUtilizationPercentage(),
				a.getStatus(),
				a.getCluster() != null ? a.getCluster().getId() : null,
				a.getCluster() != null ? a.getCluster().getName() : "Reassignment Route");
	}

	private Route toRouteDto(RouteEntity r) {
		AssignmentEntity a = r.getAssignment();
		List<RouteStop> stops = routeStopRepository.findByRouteIdOrderByStopOrderAsc(r.getId()).stream()
				.map(this::toRouteStopDto).toList();
		return new Route(
				r.getId(), r.getRouteCode(),
				a.getCluster() != null ? a.getCluster().getClusterCode() : "REASG",
				a.getDriver().getId(), resolveDriverName(a.getDriver()),
				a.getVehicle().getId(), a.getVehicle().getRegistrationNumber(),
				a.getCluster() != null ? a.getCluster().getZone() : "Recovery Zone",
				stops.size(), r.getTotalDistanceKm(), r.getEstimatedDurationMinutes(),
				r.getStatus(), r.isOptimized(), stops);
	}

	private RouteStop toRouteStopDto(RouteStopEntity s) {
		Parcel p = s.getParcel();
		DeliveryAddress addr = p.getDeliveryAddress();
		String addressLine = addr.getAddressLine1() + ", " + addr.getCity();
		String window = p.getDeliveryDeadline() != null
				? "Before " + p.getDeliveryDeadline().format(DateTimeFormatter.ofPattern("MMM dd HH:mm"))
				: "Standard";
		return new RouteStop(
				s.getId(), s.getRoute().getId(), s.getStopOrder(),
				p.getTrackingNumber(), p.getRecipientName(), addressLine,
				s.getLatitude(), s.getLongitude(), p.getWeightKg().doubleValue(),
				window, s.getEstimatedArrival(), s.getStatus());
	}
}
