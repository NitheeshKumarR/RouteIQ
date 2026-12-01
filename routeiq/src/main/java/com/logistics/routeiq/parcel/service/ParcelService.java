package com.logistics.routeiq.parcel.service;

import com.logistics.routeiq.model.Driver;
import com.logistics.routeiq.model.User;
import com.logistics.routeiq.parcel.dto.Member2Dtos.*;
import com.logistics.routeiq.parcel.model.DeliveryAddress;
import com.logistics.routeiq.parcel.model.Parcel;
import com.logistics.routeiq.parcel.model.Parcel.ParcelStatus;
import com.logistics.routeiq.parcel.model.ParcelStatusHistory;
import com.logistics.routeiq.parcel.repository.DeliveryAddressRepository;
import com.logistics.routeiq.parcel.repository.ParcelRepository;
import com.logistics.routeiq.parcel.repository.ParcelStatusHistoryRepository;
import com.logistics.routeiq.repository.DriverRepository;
import com.logistics.routeiq.repository.UserRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ParcelService {

	private final ParcelRepository parcelRepository;
	private final DeliveryAddressRepository addressRepository;
	private final ParcelStatusHistoryRepository historyRepository;
	private final TrackingNumberGenerator trackingNumberGenerator;
	private final ParcelTrackingService trackingService;
	private final UserRepository userRepository;
	private final DriverRepository driverRepository;
	private final Optional<PodLookupPort> podLookupPort;
	private final Optional<AssignmentLookupPort> assignmentLookupPort;

	public ParcelService(
			ParcelRepository parcelRepository,
			DeliveryAddressRepository addressRepository,
			ParcelStatusHistoryRepository historyRepository,
			TrackingNumberGenerator trackingNumberGenerator,
			ParcelTrackingService trackingService,
			UserRepository userRepository,
			DriverRepository driverRepository,
			Optional<PodLookupPort> podLookupPort,
			Optional<AssignmentLookupPort> assignmentLookupPort) {
		this.parcelRepository = parcelRepository;
		this.addressRepository = addressRepository;
		this.historyRepository = historyRepository;
		this.trackingNumberGenerator = trackingNumberGenerator;
		this.trackingService = trackingService;
		this.userRepository = userRepository;
		this.driverRepository = driverRepository;
		this.podLookupPort = podLookupPort;
		this.assignmentLookupPort = assignmentLookupPort;
	}

	@Transactional
	public ParcelDetailResponse createParcel(CreateParcelRequest req, Authentication auth) {
		boolean isAdmin = isAdmin(auth);
		Long ownerCustomerId;
		String actorName = auth.getName();

		if (isAdmin && req.customerId() != null) {
			User targetCustomer = userRepository.findById(req.customerId())
					.orElseThrow(() -> new NoSuchElementException("Customer not found: " + req.customerId()));
			ownerCustomerId = targetCustomer.getId();
		} else {
			User currentUser = userRepository.findByUsernameIgnoreCase(auth.getName())
					.orElseGet(() -> isAdmin ? null : null);
			if (currentUser == null) {
				if (isAdmin) {
					throw new IllegalArgumentException("Admin parcel creation requires a valid customerId");
				}
				throw new AccessDeniedException("Customer account not found");
			}
			ownerCustomerId = currentUser.getId();
		}

		if (req.deliveryDeadline().isBefore(LocalDateTime.now().minusMinutes(5))) {
			throw new IllegalArgumentException("Delivery deadline must be in the future");
		}

		DeliveryAddress snapshot = buildAddressSnapshot(req, ownerCustomerId);
		DeliveryAddress savedAddr = addressRepository.save(snapshot);

		Parcel parcel = new Parcel();
		parcel.setTrackingNumber(trackingNumberGenerator.nextTrackingNumber());
		parcel.setCustomerId(ownerCustomerId);
		parcel.setRecipientName(req.recipientName().trim());
		parcel.setRecipientPhone(req.recipientPhone().trim());
		parcel.setRecipientEmail(blankToNull(req.recipientEmail()));
		parcel.setDescription(req.description().trim());
		parcel.setCategory(blankToNull(req.category()));
		parcel.setWeightKg(req.weightKg());
		parcel.setLengthCm(req.lengthCm());
		parcel.setWidthCm(req.widthCm());
		parcel.setHeightCm(req.heightCm());
		parcel.setDeliveryInstructions(blankToNull(req.deliveryInstructions()));
		parcel.setDeliveryDeadline(req.deliveryDeadline());
		parcel.setDeliveryAddress(savedAddr);
		parcel.setStatus(ParcelStatus.CREATED);

		Parcel saved = parcelRepository.save(parcel);

		trackingService.recordEvent(
				saved.getId(),
				"PARCEL_CREATED",
				ParcelStatus.CREATED,
				"Parcel registered and ready for dispatch clustering",
				savedAddr.getCity() + (savedAddr.getState() != null ? ", " + savedAddr.getState() : ""),
				"PARCEL_MANAGEMENT",
				ownerCustomerId,
				actorName,
				null, null, null, null,
				"CREATED-" + saved.getId());

		return toDetailDto(saved);
	}

	private DeliveryAddress buildAddressSnapshot(CreateParcelRequest req, Long ownerCustomerId) {
		DeliveryAddress snapshot = new DeliveryAddress();
		snapshot.setSavedAddress(false);
		snapshot.setActive(true);
		snapshot.setCustomerId(ownerCustomerId);
		snapshot.setRecipientName(req.recipientName().trim());

		if (req.savedAddressId() != null) {
			DeliveryAddress saved = addressRepository
					.findByIdAndCustomerIdAndSavedAddressTrueAndActiveTrue(req.savedAddressId(), ownerCustomerId)
					.orElseThrow(() -> new IllegalArgumentException("Saved delivery address not found for your account"));
			snapshot.setAddressLine1(saved.getAddressLine1());
			snapshot.setAddressLine2(saved.getAddressLine2());
			snapshot.setLandmark(saved.getLandmark());
			snapshot.setCity(saved.getCity());
			snapshot.setState(saved.getState());
			snapshot.setPostalCode(saved.getPostalCode());
			snapshot.setCountry(saved.getCountry());
			snapshot.setLatitude(saved.getLatitude());
			snapshot.setLongitude(saved.getLongitude());
			return snapshot;
		}

		AddressRequest addr = req.deliveryAddress();
		if (addr == null) {
			throw new IllegalArgumentException("Delivery address is required");
		}
		validateCoordinates(addr.latitude(), addr.longitude());
		snapshot.setAddressLine1(addr.addressLine1().trim());
		snapshot.setAddressLine2(blankToNull(addr.addressLine2()));
		snapshot.setLandmark(blankToNull(addr.landmark()));
		snapshot.setCity(addr.city().trim());
		snapshot.setState(blankToNull(addr.state()));
		snapshot.setPostalCode(addr.postalCode().trim());
		snapshot.setCountry(addr.country() != null && !addr.country().isBlank() ? addr.country().trim() : "India");
		snapshot.setLatitude(addr.latitude());
		snapshot.setLongitude(addr.longitude());
		return snapshot;
	}

	@Transactional(readOnly = true)
	public Page<ParcelSummaryResponse> listAdminParcels(String statusStr, String search, Pageable pageable) {
		ParcelStatus status = parseStatusOrNull(statusStr);
		String q = (search != null && !search.isBlank()) ? "%" + search.trim().toLowerCase() + "%" : "";
		return parcelRepository.searchParcels(null, status, q, pageable).map(this::toSummaryDto);
	}

	@Transactional(readOnly = true)
	public Page<ParcelSummaryResponse> listCustomerOrders(Long customerId, String statusStr, String search, Pageable pageable) {
		ParcelStatus status = parseStatusOrNull(statusStr);
		String q = (search != null && !search.isBlank()) ? "%" + search.trim().toLowerCase() + "%" : "";
		return parcelRepository.searchParcels(customerId, status, q, pageable).map(this::toSummaryDto);
	}

	@Transactional(readOnly = true)
	public ParcelDetailResponse getParcelDetails(Long parcelId, Authentication auth) {
		Parcel parcel = parcelRepository.findById(parcelId)
				.orElseThrow(() -> new NoSuchElementException("Parcel not found: " + parcelId));
		verifyReadAccess(parcel, auth);
		return toDetailDto(parcel);
	}

	@Transactional
	public ParcelDetailResponse updateParcel(Long parcelId, UpdateParcelRequest req, Authentication auth) {
		Parcel parcel = parcelRepository.findById(parcelId)
				.orElseThrow(() -> new NoSuchElementException("Parcel not found: " + parcelId));
		boolean admin = isAdmin(auth);
		if (!admin) {
			Long customerId = resolveUserId(auth.getName());
			if (!parcel.getCustomerId().equals(customerId)) {
				throw new AccessDeniedException("You cannot edit another customer's parcel");
			}
			if (parcel.getStatus() != ParcelStatus.CREATED) {
				throw new IllegalStateException("Customers can only edit parcels while status is CREATED");
			}
		} else {
			if (parcel.getStatus() == ParcelStatus.DELIVERED || parcel.getStatus() == ParcelStatus.CANCELLED) {
				throw new IllegalStateException("Delivered or cancelled parcels cannot be modified");
			}
		}

		if (req.recipientName() != null && !req.recipientName().isBlank()) {
			parcel.setRecipientName(req.recipientName().trim());
		}
		if (req.recipientPhone() != null && !req.recipientPhone().isBlank()) {
			parcel.setRecipientPhone(req.recipientPhone().trim());
		}
		if (req.recipientEmail() != null) {
			parcel.setRecipientEmail(blankToNull(req.recipientEmail()));
		}
		if (req.description() != null && !req.description().isBlank()) {
			parcel.setDescription(req.description().trim());
		}
		if (req.category() != null) {
			parcel.setCategory(blankToNull(req.category()));
		}
		if (req.deliveryInstructions() != null) {
			parcel.setDeliveryInstructions(blankToNull(req.deliveryInstructions()));
		}
		if (admin) {
			if (req.weightKg() != null) {
				if (parcel.getCurrentAssignmentId() != null) {
					throw new IllegalStateException("Weight cannot be modified after dispatch assignment");
				}
				parcel.setWeightKg(req.weightKg());
			}
			if (req.deliveryDeadline() != null) {
				parcel.setDeliveryDeadline(req.deliveryDeadline());
			}
		}
		if (req.deliveryAddress() != null) {
			boolean addressLocked = parcel.getStatus() == ParcelStatus.IN_TRANSIT
					|| parcel.getStatus() == ParcelStatus.OUT_FOR_DELIVERY;
			AddressRequest ar = req.deliveryAddress();
			DeliveryAddress addr = parcel.getDeliveryAddress();
			if (addressLocked && (!addr.getAddressLine1().equals(ar.addressLine1()) || !addr.getCity().equals(ar.city()))) {
				throw new IllegalStateException("Street/city address cannot be changed while parcel is in transit");
			}
			validateCoordinates(ar.latitude(), ar.longitude());
			if (!addressLocked) {
				addr.setAddressLine1(ar.addressLine1().trim());
				addr.setAddressLine2(blankToNull(ar.addressLine2()));
				addr.setLandmark(blankToNull(ar.landmark()));
				addr.setCity(ar.city().trim());
				addr.setState(blankToNull(ar.state()));
				addr.setPostalCode(ar.postalCode().trim());
				if (ar.country() != null && !ar.country().isBlank()) addr.setCountry(ar.country().trim());
			}
			if (ar.latitude() != null && ar.longitude() != null) {
				addr.setLatitude(ar.latitude());
				addr.setLongitude(ar.longitude());
			}
			addressRepository.save(addr);
		}

		Parcel saved = parcelRepository.save(parcel);
		Long actorId = userRepository.findByUsernameIgnoreCase(auth.getName()).map(User::getId).orElse(0L);
		trackingService.recordEvent(
				saved.getId(),
				"PARCEL_UPDATED",
				saved.getStatus(),
				"Parcel details updated by " + (admin ? "administrator" : "customer"),
				saved.getDeliveryAddress().getCity(),
				"PARCEL_MANAGEMENT",
				actorId,
				auth.getName(),
				saved.getCurrentAssignmentId(),
				saved.getCurrentDriverId(),
				null, null,
				null);

		return toDetailDto(saved);
	}

	@Transactional
	public ParcelDetailResponse cancelParcel(Long parcelId, String reason, Authentication auth) {
		Parcel parcel = parcelRepository.findById(parcelId)
				.orElseThrow(() -> new NoSuchElementException("Parcel not found: " + parcelId));
		boolean admin = isAdmin(auth);
		Long actorId = userRepository.findByUsernameIgnoreCase(auth.getName()).map(User::getId).orElse(0L);

		if (!admin) {
			if (!parcel.getCustomerId().equals(actorId)) {
				throw new AccessDeniedException("You cannot cancel another customer's parcel");
			}
			if (parcel.getStatus() != ParcelStatus.CREATED) {
				throw new IllegalStateException("Customers can only cancel parcels before dispatch assignment");
			}
		} else {
			if (parcel.getStatus() == ParcelStatus.DELIVERED || parcel.getStatus() == ParcelStatus.CANCELLED
					|| parcel.getStatus() == ParcelStatus.OUT_FOR_DELIVERY) {
				throw new IllegalStateException("Parcel cannot be cancelled in status " + parcel.getStatus());
			}
		}

		parcel.setCancelledAt(LocalDateTime.now());
		parcel.setCancellationReason(blankToNull(reason));
		parcel.setCurrentAssignmentId(null);
		parcel.setCurrentDriverId(null);
		parcelRepository.save(parcel);

		trackingService.recordEvent(
				parcel.getId(),
				"PARCEL_CANCELLED",
				ParcelStatus.CANCELLED,
				"Parcel cancelled" + (reason != null && !reason.isBlank() ? ": " + reason.trim() : ""),
				parcel.getDeliveryAddress().getCity(),
				"PARCEL_MANAGEMENT",
				actorId,
				auth.getName(),
				null, null, null, null,
				"CANCEL-" + parcel.getId());

		return toDetailDto(parcel);
	}

	@Transactional(readOnly = true)
	public List<TrackingEventDto> getHistory(Long parcelId, Authentication auth) {
		Parcel parcel = parcelRepository.findById(parcelId)
				.orElseThrow(() -> new NoSuchElementException("Parcel not found: " + parcelId));
		verifyReadAccess(parcel, auth);
		return historyRepository.findByParcelIdOrderByEventTimeAscIdAsc(parcelId).stream()
				.map(ParcelTrackingService::toDto)
				.toList();
	}

	@Transactional(readOnly = true)
	public ParcelStatisticsResponse getAdminStatistics() {
		List<Parcel> all = parcelRepository.findAllWithAddress();
		long total = all.size();
		long pending = all.stream().filter(p -> p.getStatus() == ParcelStatus.CREATED).count();
		long assigned = all.stream().filter(p -> p.getStatus() == ParcelStatus.ASSIGNED).count();
		long inTransit = all.stream().filter(p -> p.getStatus() == ParcelStatus.IN_TRANSIT).count();
		long outForDelivery = all.stream().filter(p -> p.getStatus() == ParcelStatus.OUT_FOR_DELIVERY).count();
		long delivered = all.stream().filter(p -> p.getStatus() == ParcelStatus.DELIVERED).count();
		long delayed = all.stream().filter(p -> p.getStatus() == ParcelStatus.DELAYED).count();
		long exceptionOrReassign = all.stream().filter(p ->
				p.getStatus() == ParcelStatus.EXCEPTION
						|| p.getStatus() == ParcelStatus.REASSIGNMENT_PENDING
						|| p.getStatus() == ParcelStatus.REASSIGNED).count();
		long cancelled = all.stream().filter(p -> p.getStatus() == ParcelStatus.CANCELLED).count();
		long missingCoords = all.stream().filter(p ->
				p.getDeliveryAddress().getLatitude() == null || p.getDeliveryAddress().getLongitude() == null).count();

		return new ParcelStatisticsResponse(
				total, pending, assigned, inTransit, outForDelivery,
				delivered, delayed, exceptionOrReassign, cancelled, missingCoords);
	}

	@Transactional(readOnly = true)
	public CustomerDashboardResponse getCustomerDashboard(Long customerId) {
		List<Parcel> orders = parcelRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
		long total = orders.size();
		long pending = orders.stream().filter(p -> p.getStatus() == ParcelStatus.CREATED || p.getStatus() == ParcelStatus.ASSIGNED).count();
		long inTransit = orders.stream().filter(p ->
				p.getStatus() == ParcelStatus.IN_TRANSIT
						|| p.getStatus() == ParcelStatus.OUT_FOR_DELIVERY
						|| p.getStatus() == ParcelStatus.REASSIGNMENT_PENDING
						|| p.getStatus() == ParcelStatus.REASSIGNED).count();
		long delivered = orders.stream().filter(p -> p.getStatus() == ParcelStatus.DELIVERED).count();
		long delayed = orders.stream().filter(p ->
				p.getStatus() == ParcelStatus.DELAYED || p.getStatus() == ParcelStatus.EXCEPTION).count();
		long cancelled = orders.stream().filter(p -> p.getStatus() == ParcelStatus.CANCELLED).count();

		List<ParcelSummaryResponse> recentOrders = orders.stream().limit(6).map(this::toSummaryDto).toList();
		List<TrackingEventDto> recentUpdates = historyRepository
				.findTop15ByParcelCustomerIdOrderByEventTimeDescIdDesc(customerId).stream()
				.map(ParcelTrackingService::toDto)
				.toList();

		return new CustomerDashboardResponse(total, pending, inTransit, delivered, delayed, cancelled, recentOrders, recentUpdates);
	}

	@Transactional(readOnly = true)
	public CustomerAnalyticsResponse getCustomerAnalytics(Long customerId, int days) {
		int windowDays = Math.max(1, Math.min(days, 365));
		LocalDateTime cutoff = LocalDateTime.now().minusDays(windowDays);
		List<Parcel> all = parcelRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
				.filter(p -> !p.getCreatedAt().isBefore(cutoff))
				.toList();

		long total = all.size();
		long delivered = all.stream().filter(p -> p.getStatus() == ParcelStatus.DELIVERED).count();
		long inTransit = all.stream().filter(p ->
				p.getStatus() == ParcelStatus.IN_TRANSIT
						|| p.getStatus() == ParcelStatus.OUT_FOR_DELIVERY
						|| p.getStatus() == ParcelStatus.ASSIGNED
						|| p.getStatus() == ParcelStatus.REASSIGNED).count();
		long delayed = all.stream().filter(p ->
				p.getStatus() == ParcelStatus.DELAYED
						|| p.getStatus() == ParcelStatus.EXCEPTION
						|| p.getStatus() == ParcelStatus.REASSIGNMENT_PENDING).count();
		long cancelled = all.stream().filter(p -> p.getStatus() == ParcelStatus.CANCELLED).count();
		double completionPct = total == 0 ? 0.0 : Math.round((delivered * 1000.0) / total) / 10.0;

		Map<String, Long> byStatus = all.stream()
				.collect(Collectors.groupingBy(p -> p.getStatus().name(), Collectors.counting()));
		List<StatusCount> distribution = byStatus.entrySet().stream()
				.map(e -> new StatusCount(e.getKey(), e.getValue()))
				.toList();

		LocalDate today = LocalDate.now();
		int chartBuckets = Math.min(windowDays, 14);
		List<DailyCount> timeline = new ArrayList<>();
		for (int i = chartBuckets - 1; i >= 0; i--) {
			LocalDate day = today.minusDays(i);
			long createdOnDay = all.stream().filter(p -> p.getCreatedAt().toLocalDate().equals(day)).count();
			long deliveredOnDay = all.stream()
					.filter(p -> p.getDeliveredAt() != null && p.getDeliveredAt().toLocalDate().equals(day))
					.count();
			timeline.add(new DailyCount(day.toString(), createdOnDay, deliveredOnDay));
		}

		return new CustomerAnalyticsResponse(
				windowDays, total, delivered, inTransit, delayed, cancelled, completionPct, distribution, timeline);
	}

	// Saved customer delivery addresses
	@Transactional(readOnly = true)
	public List<AddressResponse> listSavedAddresses(Long customerId) {
		return addressRepository.findByCustomerIdAndSavedAddressTrueAndActiveTrueOrderByUpdatedAtDesc(customerId)
				.stream().map(this::toAddressDto).toList();
	}

	@Transactional
	public AddressResponse createSavedAddress(Long customerId, AddressRequest req) {
		validateCoordinates(req.latitude(), req.longitude());
		DeliveryAddress addr = new DeliveryAddress();
		addr.setCustomerId(customerId);
		addr.setSavedAddress(true);
		addr.setActive(true);
		addr.setLabel(blankToNull(req.label()));
		addr.setRecipientName(blankToNull(req.recipientName()));
		addr.setAddressLine1(req.addressLine1().trim());
		addr.setAddressLine2(blankToNull(req.addressLine2()));
		addr.setLandmark(blankToNull(req.landmark()));
		addr.setCity(req.city().trim());
		addr.setState(blankToNull(req.state()));
		addr.setPostalCode(req.postalCode().trim());
		addr.setCountry(req.country() != null && !req.country().isBlank() ? req.country().trim() : "India");
		addr.setLatitude(req.latitude());
		addr.setLongitude(req.longitude());
		return toAddressDto(addressRepository.save(addr));
	}

	@Transactional
	public AddressResponse updateSavedAddress(Long customerId, Long addressId, AddressRequest req) {
		DeliveryAddress addr = addressRepository
				.findByIdAndCustomerIdAndSavedAddressTrueAndActiveTrue(addressId, customerId)
				.orElseThrow(() -> new NoSuchElementException("Saved address not found"));
		validateCoordinates(req.latitude(), req.longitude());
		addr.setLabel(blankToNull(req.label()));
		addr.setRecipientName(blankToNull(req.recipientName()));
		addr.setAddressLine1(req.addressLine1().trim());
		addr.setAddressLine2(blankToNull(req.addressLine2()));
		addr.setLandmark(blankToNull(req.landmark()));
		addr.setCity(req.city().trim());
		addr.setState(blankToNull(req.state()));
		addr.setPostalCode(req.postalCode().trim());
		if (req.country() != null && !req.country().isBlank()) addr.setCountry(req.country().trim());
		addr.setLatitude(req.latitude());
		addr.setLongitude(req.longitude());
		return toAddressDto(addressRepository.save(addr));
	}

	@Transactional
	public void deleteSavedAddress(Long customerId, Long addressId) {
		DeliveryAddress addr = addressRepository
				.findByIdAndCustomerIdAndSavedAddressTrueAndActiveTrue(addressId, customerId)
				.orElseThrow(() -> new NoSuchElementException("Saved address not found"));
		addr.setActive(false);
		addressRepository.save(addr);
	}

	public ParcelSummaryResponse toSummaryDto(Parcel p) {
		DeliveryAddress addr = p.getDeliveryAddress();
		String customerName = userRepository.findById(p.getCustomerId())
				.map(u -> u.getDisplayName() != null ? u.getDisplayName() : u.getUsername())
				.orElse("Customer #" + p.getCustomerId());
		String driverName = resolveDriverName(p.getCurrentDriverId());
		return new ParcelSummaryResponse(
				p.getId(),
				p.getTrackingNumber(),
				p.getCustomerId(),
				customerName,
				p.getRecipientName(),
				addr.getCity(),
				addr.getState(),
				p.getWeightKg(),
				p.getStatus().name(),
				computeDeadlineStatus(p),
				p.getDeliveryDeadline(),
				p.getCurrentAssignmentId(),
				p.getCurrentDriverId(),
				driverName,
				addr.getLatitude() == null || addr.getLongitude() == null,
				p.getCreatedAt(),
				p.getUpdatedAt());
	}

	public ParcelDetailResponse toDetailDto(Parcel p) {
		String customerName = userRepository.findById(p.getCustomerId())
				.map(u -> u.getDisplayName() != null ? u.getDisplayName() : u.getUsername())
				.orElse("Customer #" + p.getCustomerId());
		String driverName = resolveDriverName(p.getCurrentDriverId());
		String vehiclePlate = p.getCurrentAssignmentId() != null
				? assignmentLookupPort.flatMap(port -> port.findVehiclePlateByAssignmentId(p.getCurrentAssignmentId())).orElse(null)
				: null;
		List<TrackingEventDto> history = historyRepository.findByParcelIdOrderByEventTimeAscIdAsc(p.getId())
				.stream().map(ParcelTrackingService::toDto).toList();
		PodSummaryDto pod = p.getStatus() == ParcelStatus.DELIVERED
				? podLookupPort.flatMap(port -> port.findByParcelId(p.getId())).orElse(null)
				: null;

		return new ParcelDetailResponse(
				p.getId(),
				p.getTrackingNumber(),
				p.getCustomerId(),
				customerName,
				p.getRecipientName(),
				p.getRecipientPhone(),
				p.getRecipientEmail(),
				p.getDescription(),
				p.getCategory(),
				p.getWeightKg(),
				p.getLengthCm(),
				p.getWidthCm(),
				p.getHeightCm(),
				p.getDeliveryInstructions(),
				p.getDeliveryDeadline(),
				computeDeadlineStatus(p),
				p.getStatus().name(),
				toAddressDto(p.getDeliveryAddress()),
				p.getCurrentAssignmentId(),
				p.getCurrentDriverId(),
				driverName,
				vehiclePlate,
				p.getCreatedAt(),
				p.getUpdatedAt(),
				p.getCancelledAt(),
				p.getCancellationReason(),
				p.getDeliveredAt(),
				history,
				pod);
	}

	private AddressResponse toAddressDto(DeliveryAddress a) {
		return new AddressResponse(
				a.getId(),
				a.getLabel(),
				a.getRecipientName(),
				a.getAddressLine1(),
				a.getAddressLine2(),
				a.getLandmark(),
				a.getCity(),
				a.getState(),
				a.getPostalCode(),
				a.getCountry(),
				a.getLatitude(),
				a.getLongitude(),
				a.getLatitude() == null || a.getLongitude() == null);
	}

	private String computeDeadlineStatus(Parcel p) {
		if (p.getStatus() == ParcelStatus.DELIVERED || p.getStatus() == ParcelStatus.CANCELLED) {
			return "COMPLETED";
		}
		if (p.getDeliveryDeadline() == null) return "ON_TRACK";
		LocalDateTime now = LocalDateTime.now();
		if (p.getDeliveryDeadline().isBefore(now)) return "OVERDUE";
		if (p.getDeliveryDeadline().isBefore(now.plusHours(12))) return "DUE_SOON";
		return "ON_TRACK";
	}

	private String resolveDriverName(Long driverId) {
		if (driverId == null) return null;
		return driverRepository.findById(driverId)
				.map(Driver::getUser)
				.map(u -> u.getDisplayName() != null ? u.getDisplayName() : u.getUsername())
				.orElse(null);
	}

	private void verifyReadAccess(Parcel parcel, Authentication auth) {
		if (auth == null || !auth.isAuthenticated()) {
			throw new AccessDeniedException("Authentication required");
		}
		if (isAdmin(auth)) return;
		Long userId = resolveUserId(auth.getName());
		if (parcel.getCustomerId().equals(userId)) return;
		boolean isDriver = auth.getAuthorities().stream().anyMatch(a -> "ROLE_DRIVER".equals(a.getAuthority()));
		if (isDriver) {
			Driver driver = driverRepository.findByUserId(userId).orElse(null);
			if (driver != null && driver.getId().equals(parcel.getCurrentDriverId())) {
				return;
			}
		}
		throw new AccessDeniedException("You do not have permission to access this parcel");
	}

	public Long resolveUserId(String username) {
		return userRepository.findByUsernameIgnoreCase(username)
				.map(User::getId)
				.orElseThrow(() -> new AccessDeniedException("User account not found"));
	}

	private boolean isAdmin(Authentication auth) {
		return auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
	}

	private void validateCoordinates(Double lat, Double lon) {
		if ((lat == null) != (lon == null)) {
			throw new IllegalArgumentException("Both latitude and longitude must be provided together");
		}
		if (lat != null && (lat < -90.0 || lat > 90.0 || lon < -180.0 || lon > 180.0)) {
			throw new IllegalArgumentException("Coordinates out of valid geographical range");
		}
	}

	private ParcelStatus parseStatusOrNull(String statusStr) {
		if (statusStr == null || statusStr.isBlank() || "ALL".equalsIgnoreCase(statusStr)) {
			return null;
		}
		try {
			return ParcelStatus.valueOf(statusStr.trim().toUpperCase());
		} catch (Exception e) {
			throw new IllegalArgumentException("Invalid parcel status filter: " + statusStr);
		}
	}

	private String blankToNull(String val) {
		return val == null || val.isBlank() ? null : val.trim();
	}
}
