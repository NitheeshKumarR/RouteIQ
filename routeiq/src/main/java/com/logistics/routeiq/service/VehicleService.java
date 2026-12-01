package com.logistics.routeiq.service;

import com.logistics.routeiq.dto.Member1Dtos.*;
import com.logistics.routeiq.model.Vehicle;
import com.logistics.routeiq.model.Vehicle.VehicleStatus;
import com.logistics.routeiq.model.Vehicle.VehicleType;
import com.logistics.routeiq.repository.VehicleRepository;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VehicleService {

	private final VehicleRepository vehicleRepository;
	private final AccountAuditService auditService;

	public VehicleService(VehicleRepository vehicleRepository, AccountAuditService auditService) {
		this.vehicleRepository = vehicleRepository;
		this.auditService = auditService;
	}

	@Transactional
	public VehicleResponse registerVehicle(VehicleRequest request, String actorUsername) {
		String reg = request.registrationNumber().trim().toUpperCase();
		if (vehicleRepository.existsByRegistrationNumberIgnoreCase(reg)) {
			throw new IllegalArgumentException("Vehicle registration number already exists: " + reg);
		}
		validateVehicleFields(request);

		Vehicle v = new Vehicle();
		v.setRegistrationNumber(reg);
		v.setVehicleType(parseVehicleType(request.vehicleType()));
		v.setBrand(blankToNull(request.brand()));
		v.setModel(blankToNull(request.model()));
		v.setManufacturingYear(request.manufacturingYear());
		v.setColour(blankToNull(request.colour()));
		v.setFuelType(blankToNull(request.fuelType()));
		v.setMaxLoadCapacityKg(request.maxLoadCapacityKg());
		v.setStatus(VehicleStatus.AVAILABLE);
		v.setInsuranceExpiryDate(request.insuranceExpiryDate());
		v.setFitnessCertificateExpiryDate(request.fitnessCertificateExpiryDate());
		v.setPollutionCertificateExpiryDate(request.pollutionCertificateExpiryDate());

		Vehicle saved = vehicleRepository.save(v);
		auditService.log(null, actorUsername, "VEHICLE_REGISTERED", "VEHICLE", saved.getId(),
				"Registered vehicle " + saved.getRegistrationNumber());
		return toDto(saved);
	}

	@Transactional(readOnly = true)
	public Page<VehicleResponse> listVehicles(String typeStr, String statusStr, String search, Pageable pageable) {
		VehicleType type = (typeStr != null && !typeStr.isBlank() && !"ALL".equalsIgnoreCase(typeStr))
				? parseVehicleType(typeStr)
				: null;
		VehicleStatus status = (statusStr != null && !statusStr.isBlank() && !"ALL".equalsIgnoreCase(statusStr))
				? parseVehicleStatus(statusStr)
				: null;
		String searchFilter = (search != null && !search.isBlank())
				? "%" + search.trim().toLowerCase() + "%"
				: "";
		return vehicleRepository.searchVehicles(type, status, searchFilter, pageable).map(this::toDto);
	}

	@Transactional(readOnly = true)
	public List<VehicleResponse> listExpiringVehicles(int days) {
		LocalDate threshold = LocalDate.now().plusDays(Math.max(0, days));
		return vehicleRepository.findWithDocumentsExpiringBy(threshold).stream()
				.map(this::toDto)
				.toList();
	}

	@Transactional(readOnly = true)
	public VehicleResponse getVehicleById(Long id) {
		return toDto(vehicleRepository.findById(id)
				.orElseThrow(() -> new NoSuchElementException("Vehicle not found: " + id)));
	}

	@Transactional
	public VehicleResponse updateVehicle(Long id, VehicleRequest request, String actorUsername) {
		Vehicle v = vehicleRepository.findById(id)
				.orElseThrow(() -> new NoSuchElementException("Vehicle not found: " + id));
		String reg = request.registrationNumber().trim().toUpperCase();
		if (!reg.equalsIgnoreCase(v.getRegistrationNumber())
				&& vehicleRepository.existsByRegistrationNumberIgnoreCase(reg)) {
			throw new IllegalArgumentException("Vehicle registration number already exists: " + reg);
		}
		validateVehicleFields(request);

		v.setRegistrationNumber(reg);
		v.setVehicleType(parseVehicleType(request.vehicleType()));
		v.setBrand(blankToNull(request.brand()));
		v.setModel(blankToNull(request.model()));
		v.setManufacturingYear(request.manufacturingYear());
		v.setColour(blankToNull(request.colour()));
		v.setFuelType(blankToNull(request.fuelType()));
		v.setMaxLoadCapacityKg(request.maxLoadCapacityKg());
		v.setInsuranceExpiryDate(request.insuranceExpiryDate());
		v.setFitnessCertificateExpiryDate(request.fitnessCertificateExpiryDate());
		v.setPollutionCertificateExpiryDate(request.pollutionCertificateExpiryDate());

		Vehicle saved = vehicleRepository.save(v);
		auditService.log(null, actorUsername, "VEHICLE_UPDATED", "VEHICLE", saved.getId(),
				"Updated vehicle " + saved.getRegistrationNumber());
		return toDto(saved);
	}

	@Transactional
	public VehicleResponse updateVehicleStatus(Long id, VehicleStatus nextStatus, String actorUsername) {
		Vehicle v = vehicleRepository.findById(id)
				.orElseThrow(() -> new NoSuchElementException("Vehicle not found: " + id));
		VehicleStatus current = v.getStatus();
		if (current == nextStatus) {
			return toDto(v);
		}
		if (current == VehicleStatus.IN_USE && (nextStatus == VehicleStatus.MAINTENANCE || nextStatus == VehicleStatus.INACTIVE)) {
			throw new IllegalStateException("Cannot move an IN_USE vehicle to " + nextStatus + " while on active dispatch");
		}
		v.setStatus(nextStatus);
		Vehicle saved = vehicleRepository.save(v);
		auditService.log(null, actorUsername, "VEHICLE_STATUS_" + nextStatus.name(), "VEHICLE", saved.getId(),
				"Vehicle " + saved.getRegistrationNumber() + " status changed from " + current + " to " + nextStatus);
		return toDto(saved);
	}

	@Transactional
	public VehicleResponse deactivateVehicle(Long id, String actorUsername) {
		return updateVehicleStatus(id, VehicleStatus.INACTIVE, actorUsername);
	}

	public VehicleStatisticsResponse getStatistics() {
		long total = vehicleRepository.count();
		long available = vehicleRepository.countByStatus(VehicleStatus.AVAILABLE);
		long inUse = vehicleRepository.countByStatus(VehicleStatus.IN_USE);
		long maintenance = vehicleRepository.countByStatus(VehicleStatus.MAINTENANCE);
		long inactive = vehicleRepository.countByStatus(VehicleStatus.INACTIVE);
		long expiring = vehicleRepository.findWithDocumentsExpiringBy(LocalDate.now().plusDays(30)).size();
		return new VehicleStatisticsResponse(total, available, inUse, maintenance, inactive, expiring);
	}

	public VehicleResponse toDto(Vehicle v) {
		LocalDate today = LocalDate.now();
		LocalDate soon = today.plusDays(30);
		boolean expired = isBeforeOrEqual(v.getInsuranceExpiryDate(), today)
				|| isBeforeOrEqual(v.getFitnessCertificateExpiryDate(), today)
				|| isBeforeOrEqual(v.getPollutionCertificateExpiryDate(), today);
		boolean expiring = !expired && (isBeforeOrEqual(v.getInsuranceExpiryDate(), soon)
				|| isBeforeOrEqual(v.getFitnessCertificateExpiryDate(), soon)
				|| isBeforeOrEqual(v.getPollutionCertificateExpiryDate(), soon));
		return new VehicleResponse(
				v.getId(),
				v.getRegistrationNumber(),
				v.getVehicleType().name(),
				v.getBrand(),
				v.getModel(),
				v.getManufacturingYear(),
				v.getColour(),
				v.getFuelType(),
				v.getMaxLoadCapacityKg(),
				v.getStatus().name(),
				v.getInsuranceExpiryDate(),
				v.getFitnessCertificateExpiryDate(),
				v.getPollutionCertificateExpiryDate(),
				expired,
				expiring,
				v.getCreatedAt(),
				v.getUpdatedAt());
	}

	private boolean isBeforeOrEqual(LocalDate date, LocalDate target) {
		return date != null && !date.isAfter(target);
	}

	private void validateVehicleFields(VehicleRequest request) {
		if (request.maxLoadCapacityKg() <= 0) {
			throw new IllegalArgumentException("Maximum load capacity must be greater than zero");
		}
		if (request.manufacturingYear() != null) {
			int currentYear = Year.now().getValue();
			if (request.manufacturingYear() < 1980 || request.manufacturingYear() > currentYear + 1) {
				throw new IllegalArgumentException("Manufacturing year must be between 1980 and " + (currentYear + 1));
			}
		}
	}

	public VehicleType parseVehicleType(String val) {
		try {
			return VehicleType.valueOf(val.trim().toUpperCase());
		} catch (Exception e) {
			throw new IllegalArgumentException("Invalid vehicle type: " + val);
		}
	}

	public VehicleStatus parseVehicleStatus(String val) {
		try {
			return VehicleStatus.valueOf(val.trim().toUpperCase());
		} catch (Exception e) {
			throw new IllegalArgumentException("Invalid vehicle status: " + val);
		}
	}

	private String blankToNull(String val) {
		return val == null || val.isBlank() ? null : val.trim();
	}
}
