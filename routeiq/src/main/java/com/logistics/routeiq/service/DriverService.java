package com.logistics.routeiq.service;

import com.logistics.routeiq.dto.Member1Dtos.*;
import com.logistics.routeiq.model.Driver;
import com.logistics.routeiq.model.User;
import com.logistics.routeiq.repository.DriverRepository;
import com.logistics.routeiq.repository.UserRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DriverService {

	private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".pdf", ".png", ".jpg", ".jpeg");
	private static final long MAX_DOC_BYTES = 5L * 1024 * 1024;

	private final DriverRepository driverRepository;
	private final UserRepository userRepository;
	private final AccountAuditService auditService;

	@Value("${routeiq.storage.upload-dir:uploads}")
	private String uploadDir;

	public DriverService(
			DriverRepository driverRepository,
			UserRepository userRepository,
			AccountAuditService auditService) {
		this.driverRepository = driverRepository;
		this.userRepository = userRepository;
		this.auditService = auditService;
	}

	@Transactional(readOnly = true)
	public DriverResponse getOwnDriverProfile(String username) {
		Driver driver = driverRepository.findByUserUsernameIgnoreCase(username)
				.orElseThrow(() -> new NoSuchElementException("Driver profile not found"));
		return toDto(driver);
	}

	@Transactional
	public DriverResponse updateOwnDriverProfile(String username, DriverUpdateRequest request) {
		Driver driver = driverRepository.findByUserUsernameIgnoreCase(username)
				.orElseThrow(() -> new NoSuchElementException("Driver profile not found"));
		User user = driver.getUser();

		if (request.phoneNumber() != null) {
			String phone = blankToNull(request.phoneNumber());
			driver.setPhoneNumber(phone);
			user.setPhoneNumber(phone);
		}
		if (request.address() != null) {
			String addr = blankToNull(request.address());
			driver.setAddress(addr);
			user.setAddress(addr);
		}
		if (request.emergencyContact() != null) {
			driver.setEmergencyContact(blankToNull(request.emergencyContact()));
		}
		if (request.licenseNumber() != null && !request.licenseNumber().isBlank()) {
			String nextLic = request.licenseNumber().trim();
			if (!nextLic.equals(driver.getLicenseNumber())) {
				driver.setLicenseNumber(nextLic);
				driver.setLicenseVerificationStatus("PENDING");
			}
		}
		if (request.licenseExpiryDate() != null) {
			if (!request.licenseExpiryDate().isAfter(LocalDate.now())) {
				throw new IllegalArgumentException("Licence expiry date must be in the future");
			}
			driver.setLicenseExpiryDate(request.licenseExpiryDate());
			if ("EXPIRED".equalsIgnoreCase(driver.getLicenseVerificationStatus())) {
				driver.setLicenseVerificationStatus("PENDING");
			}
		}

		userRepository.save(user);
		Driver saved = driverRepository.save(driver);
		auditService.log(user.getId(), user.getUsername(), "DRIVER_PROFILE_UPDATED", "DRIVER", saved.getId(),
				"Driver updated profile/licence information");
		return toDto(saved);
	}

	@Transactional
	public DriverResponse uploadLicenseDocument(String username, MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new IllegalArgumentException("Document file is required");
		}
		if (file.getSize() > MAX_DOC_BYTES) {
			throw new IllegalArgumentException("Document size exceeds 5 MB limit");
		}
		String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "license.pdf";
		String lower = originalName.toLowerCase();
		String ext = ALLOWED_EXTENSIONS.stream().filter(lower::endsWith).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("Allowed licence file types: PDF, PNG, JPG, JPEG"));

		Driver driver = driverRepository.findByUserUsernameIgnoreCase(username)
				.orElseThrow(() -> new NoSuchElementException("Driver profile not found"));

		try {
			Path dir = Paths.get(uploadDir, "driver-docs").toAbsolutePath().normalize();
			Files.createDirectories(dir);
			String storedName = "driver-" + driver.getId() + "-" + UUID.randomUUID() + ext;
			Path target = dir.resolve(storedName).normalize();
			if (!target.startsWith(dir)) {
				throw new IllegalArgumentException("Invalid file path");
			}
			Files.write(target, file.getBytes());
			driver.setLicenseDocumentName(originalName.replaceAll("[^a-zA-Z0-9._-]", "_"));
			driver.setLicenseDocumentRef(target.toString());
			driver.setLicenseDocumentUploadedAt(LocalDateTime.now());
			driver.setLicenseVerificationStatus("PENDING");
			Driver saved = driverRepository.save(driver);
			auditService.log(driver.getUser().getId(), username, "DRIVER_DOC_UPLOADED", "DRIVER", saved.getId(),
					"Uploaded licence document: " + saved.getLicenseDocumentName());
			return toDto(saved);
		} catch (IOException e) {
			throw new IllegalStateException("Could not store uploaded licence document", e);
		}
	}

	@Transactional(readOnly = true)
	public Path resolveLicenseDocumentPath(Long driverId, String requesterUsername, boolean isAdmin) {
		Driver driver = driverRepository.findById(driverId)
				.orElseThrow(() -> new NoSuchElementException("Driver not found: " + driverId));
		if (!isAdmin && !driver.getUser().getUsername().equalsIgnoreCase(requesterUsername)) {
			throw new org.springframework.security.access.AccessDeniedException("Not authorized to view this document");
		}
		if (driver.getLicenseDocumentRef() == null || driver.getLicenseDocumentRef().isBlank()) {
			throw new NoSuchElementException("No licence document uploaded for this driver");
		}
		return Paths.get(driver.getLicenseDocumentRef());
	}

	@Transactional(readOnly = true)
	public Page<DriverResponse> listDrivers(String approvalStatus, String availability, String search, Pageable pageable) {
		String appFilter = (approvalStatus != null && !approvalStatus.isBlank() && !"ALL".equalsIgnoreCase(approvalStatus))
				? approvalStatus.trim().toUpperCase()
				: "";
		String availFilter = (availability != null && !availability.isBlank() && !"ALL".equalsIgnoreCase(availability))
				? availability.trim().toUpperCase()
				: "";
		String searchFilter = (search != null && !search.isBlank())
				? "%" + search.trim().toLowerCase() + "%"
				: "";
		return driverRepository.searchDrivers(appFilter, availFilter, searchFilter, pageable).map(this::toDto);
	}

	@Transactional(readOnly = true)
	public List<DriverResponse> listPendingDrivers() {
		return driverRepository.findByApprovalStatusOrderByCreatedAtDesc("PENDING").stream()
				.map(this::toDto)
				.toList();
	}

	@Transactional(readOnly = true)
	public DriverResponse getDriverById(Long id) {
		Driver driver = driverRepository.findById(id)
				.orElseThrow(() -> new NoSuchElementException("Driver not found: " + id));
		return toDto(driver);
	}

	@Transactional
	public DriverResponse approveDriver(Long id, String adminUsername) {
		Driver driver = driverRepository.findById(id)
				.orElseThrow(() -> new NoSuchElementException("Driver not found: " + id));

		if (driver.getLicenseNumber() == null || driver.getLicenseNumber().isBlank()) {
			throw new IllegalArgumentException("Cannot approve driver without a valid driving licence number");
		}
		if (driver.getLicenseExpiryDate() != null && !driver.getLicenseExpiryDate().isAfter(LocalDate.now())) {
			driver.setLicenseVerificationStatus("EXPIRED");
			driverRepository.save(driver);
			throw new IllegalArgumentException("Cannot approve driver with an expired driving licence");
		}

		Long adminId = resolveAdminId(adminUsername);
		driver.setApprovalStatus("APPROVED");
		driver.setLicenseVerificationStatus("VERIFIED");
		driver.setRejectionReason(null);
		driver.setApprovalTimestamp(LocalDateTime.now());
		driver.setApprovingAdminId(adminId);
		if ("UNAVAILABLE".equalsIgnoreCase(driver.getStatus())) {
			driver.setStatus("AVAILABLE");
		}

		User user = driver.getUser();
		user.setEnabled(true);
		user.setAccountStatus("ACTIVE");
		userRepository.save(user);
		Driver saved = driverRepository.save(driver);

		auditService.log(adminId, adminUsername, "DRIVER_APPROVED", "DRIVER", saved.getId(),
				"Approved driver application for @" + user.getUsername());
		return toDto(saved);
	}

	@Transactional
	public DriverResponse rejectDriver(Long id, DriverDecisionRequest request, String adminUsername) {
		if (request == null || request.reason() == null || request.reason().isBlank()) {
			throw new IllegalArgumentException("A rejection reason is mandatory");
		}
		Driver driver = driverRepository.findById(id)
				.orElseThrow(() -> new NoSuchElementException("Driver not found: " + id));

		Long adminId = resolveAdminId(adminUsername);
		driver.setApprovalStatus("REJECTED");
		driver.setLicenseVerificationStatus("REJECTED");
		driver.setRejectionReason(request.reason().trim());
		driver.setApprovalTimestamp(LocalDateTime.now());
		driver.setApprovingAdminId(adminId);
		driver.setStatus("UNAVAILABLE");

		User user = driver.getUser();
		user.setAccountStatus("REJECTED");
		userRepository.save(user);
		Driver saved = driverRepository.save(driver);

		auditService.log(adminId, adminUsername, "DRIVER_REJECTED", "DRIVER", saved.getId(),
				"Rejected driver @" + user.getUsername() + ": " + request.reason().trim());
		return toDto(saved);
	}

	@Transactional
	public DriverResponse updateDriverApprovalStatus(Long id, String targetStatus, String reason, String adminUsername) {
		Driver driver = driverRepository.findById(id)
				.orElseThrow(() -> new NoSuchElementException("Driver not found: " + id));
		String normalized = targetStatus != null ? targetStatus.trim().toUpperCase() : "";
		if (!normalized.equals("SUSPENDED") && !normalized.equals("APPROVED")) {
			throw new IllegalArgumentException("Allowed driver status updates: SUSPENDED or APPROVED (reactivate)");
		}
		User user = driver.getUser();
		Long adminId = resolveAdminId(adminUsername);

		if ("SUSPENDED".equals(normalized)) {
			driver.setApprovalStatus("SUSPENDED");
			driver.setStatus("UNAVAILABLE");
			user.setEnabled(false);
			user.setAccountStatus("SUSPENDED");
			if (reason != null && !reason.isBlank()) {
				driver.setRejectionReason(reason.trim());
			}
		} else {
			if (!"SUSPENDED".equalsIgnoreCase(driver.getApprovalStatus())
					&& !"APPROVED".equalsIgnoreCase(driver.getApprovalStatus())) {
				throw new IllegalArgumentException("Only previously approved/suspended drivers can be reactivated here");
			}
			driver.setApprovalStatus("APPROVED");
			driver.setRejectionReason(null);
			user.setEnabled(true);
			user.setAccountStatus("ACTIVE");
		}
		userRepository.save(user);
		Driver saved = driverRepository.save(driver);
		auditService.log(adminId, adminUsername, "DRIVER_STATUS_" + normalized, "DRIVER", saved.getId(),
				reason != null ? reason : ("Driver approval status set to " + normalized));
		return toDto(saved);
	}

	public DriverStatisticsResponse getStatistics() {
		long total = driverRepository.count();
		long pending = driverRepository.countByApprovalStatus("PENDING");
		long approved = driverRepository.countByApprovalStatus("APPROVED");
		long rejected = driverRepository.countByApprovalStatus("REJECTED");
		long suspended = driverRepository.countByApprovalStatus("SUSPENDED");
		long available = driverRepository.countByApprovalStatusAndStatus("APPROVED", "AVAILABLE");
		long expired = driverRepository.findAll().stream()
				.filter(d -> d.getLicenseExpiryDate() != null && !d.getLicenseExpiryDate().isAfter(LocalDate.now()))
				.count();
		return new DriverStatisticsResponse(total, pending, approved, rejected, suspended, available, expired);
	}

	public DriverResponse toDto(Driver driver) {
		User u = driver.getUser();
		boolean expired = driver.getLicenseExpiryDate() != null
				&& !driver.getLicenseExpiryDate().isAfter(LocalDate.now());
		return new DriverResponse(
				driver.getId(),
				u.getId(),
				u.getUsername(),
				u.getEmail(),
				u.getDisplayName(),
				u.getAccountStatus(),
				driver.getLicenseNumber(),
				driver.getLicenseExpiryDate(),
				expired,
				expired ? "EXPIRED" : driver.getLicenseVerificationStatus(),
				driver.getLicenseDocumentName(),
				driver.getLicenseDocumentRef() != null && !driver.getLicenseDocumentRef().isBlank(),
				driver.getPhoneNumber() != null ? driver.getPhoneNumber() : u.getPhoneNumber(),
				driver.getAddress() != null ? driver.getAddress() : u.getAddress(),
				driver.getEmergencyContact(),
				driver.getStatus(),
				driver.getApprovalStatus(),
				driver.getRejectionReason(),
				driver.getApprovalTimestamp(),
				driver.getApprovingAdminId(),
				driver.getCreatedAt(),
				driver.getUpdatedAt());
	}

	private Long resolveAdminId(String adminUsername) {
		return userRepository.findByUsernameIgnoreCase(adminUsername).map(User::getId).orElse(0L);
	}

	private String blankToNull(String val) {
		return val == null || val.isBlank() ? null : val.trim();
	}
}
