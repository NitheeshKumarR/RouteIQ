package com.logistics.routeiq.operations.service;

import com.logistics.routeiq.dispatch.entity.AssignmentEntity;
import com.logistics.routeiq.model.Driver;
import com.logistics.routeiq.model.User;
import com.logistics.routeiq.operations.model.ProofOfDelivery;
import com.logistics.routeiq.operations.repository.ProofOfDeliveryRepository;
import com.logistics.routeiq.parcel.dto.Member2Dtos.PodSummaryDto;
import com.logistics.routeiq.parcel.model.Parcel;
import com.logistics.routeiq.parcel.service.PodLookupPort;
import com.logistics.routeiq.repository.DriverRepository;
import com.logistics.routeiq.repository.UserRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ProofOfDeliveryService implements PodLookupPort {

	private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".png", ".jpg", ".jpeg", ".pdf");
	private static final long MAX_POD_BYTES = 5L * 1024 * 1024;

	private final ProofOfDeliveryRepository podRepository;
	private final UserRepository userRepository;
	private final DriverRepository driverRepository;

	@Value("${routeiq.storage.upload-dir:uploads}")
	private String uploadDir;

	public ProofOfDeliveryService(
			ProofOfDeliveryRepository podRepository,
			UserRepository userRepository,
			DriverRepository driverRepository) {
		this.podRepository = podRepository;
		this.userRepository = userRepository;
		this.driverRepository = driverRepository;
	}

	@Override
	public Optional<PodSummaryDto> findByParcelId(Long parcelId) {
		return podRepository.findByParcelId(parcelId).map(this::toDto);
	}

	@Transactional
	public PodSummaryDto recordPod(
			Parcel parcel,
			AssignmentEntity assignment,
			Driver driver,
			String recipientName,
			Boolean recipientConfirmed,
			String remarks,
			String deliveryLocation,
			MultipartFile file) {

		if (recipientName == null || recipientName.isBlank()) {
			throw new IllegalArgumentException("Recipient name is required for Proof of Delivery");
		}
		if (!Boolean.TRUE.equals(recipientConfirmed)) {
			throw new IllegalArgumentException("Recipient delivery confirmation is required before completing delivery");
		}
		if (podRepository.existsByParcelId(parcel.getId())) {
			throw new IllegalStateException("Proof of Delivery has already been submitted for this parcel");
		}

		ProofOfDelivery pod = new ProofOfDelivery();
		pod.setParcel(parcel);
		pod.setAssignment(assignment);
		pod.setDriver(driver);
		pod.setRecipientName(recipientName.trim());
		pod.setRecipientConfirmed(true);
		pod.setRemarks(remarks != null && !remarks.isBlank() ? remarks.trim() : null);
		pod.setDeliveryLocation(deliveryLocation != null && !deliveryLocation.isBlank() ? deliveryLocation.trim() : null);
		pod.setDeliveredAt(LocalDateTime.now());

		if (file != null && !file.isEmpty()) {
			if (file.getSize() > MAX_POD_BYTES) {
				throw new IllegalArgumentException("POD attachment exceeds 5 MB limit");
			}
			String orig = file.getOriginalFilename() != null ? file.getOriginalFilename() : "pod.png";
			String lower = orig.toLowerCase();
			String ext = ALLOWED_EXTENSIONS.stream().filter(lower::endsWith).findFirst()
					.orElseThrow(() -> new IllegalArgumentException("Allowed POD file types: PNG, JPG, JPEG, PDF"));
			try {
				Path dir = Paths.get(uploadDir, "pod-files").toAbsolutePath().normalize();
				Files.createDirectories(dir);
				String stored = "pod-parcel-" + parcel.getId() + "-" + UUID.randomUUID() + ext;
				Path target = dir.resolve(stored).normalize();
				if (!target.startsWith(dir)) {
					throw new IllegalArgumentException("Invalid file path");
				}
				Files.write(target, file.getBytes());
				pod.setFileName(orig.replaceAll("[^a-zA-Z0-9._-]", "_"));
				pod.setFileRef(target.toString());
			} catch (IOException e) {
				throw new IllegalStateException("Failed to store POD attachment", e);
			}
		}

		return toDto(podRepository.save(pod));
	}

	public Path resolveAuthorizedPodFile(Long parcelId, Authentication auth) {
		ProofOfDelivery pod = podRepository.findByParcelId(parcelId)
				.orElseThrow(() -> new NoSuchElementException("Proof of Delivery not found for parcel " + parcelId));

		boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
		if (!isAdmin) {
			User user = userRepository.findByUsernameIgnoreCase(auth.getName())
					.orElseThrow(() -> new AccessDeniedException("Unauthorized"));
			boolean isCustomerOwner = pod.getParcel().getCustomerId().equals(user.getId());
			boolean isAssignedDriver = driverRepository.findByUserId(user.getId())
					.map(d -> d.getId().equals(pod.getDriver().getId()))
					.orElse(false);
			if (!isCustomerOwner && !isAssignedDriver) {
				throw new AccessDeniedException("You do not have permission to access this Proof of Delivery file");
			}
		}
		if (pod.getFileRef() == null || pod.getFileRef().isBlank()) {
			throw new NoSuchElementException("No image or signature file attached to this Proof of Delivery");
		}
		return Paths.get(pod.getFileRef());
	}

	public PodSummaryDto toDto(ProofOfDelivery pod) {
		String driverName = pod.getDriver().getUser().getDisplayName() != null
				? pod.getDriver().getUser().getDisplayName()
				: pod.getDriver().getUser().getUsername();
		boolean hasFile = pod.getFileRef() != null && !pod.getFileRef().isBlank();
		return new PodSummaryDto(
				pod.getId(),
				pod.getRecipientName(),
				pod.isRecipientConfirmed(),
				pod.getRemarks(),
				pod.getDeliveryLocation(),
				hasFile,
				hasFile ? "/api/driver-operations/parcels/" + pod.getParcel().getId() + "/pod/file" : null,
				pod.getDeliveredAt(),
				driverName);
	}
}
