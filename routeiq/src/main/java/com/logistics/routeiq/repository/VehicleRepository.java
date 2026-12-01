package com.logistics.routeiq.repository;

import com.logistics.routeiq.model.Vehicle;
import com.logistics.routeiq.model.Vehicle.VehicleStatus;
import com.logistics.routeiq.model.Vehicle.VehicleType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

	Optional<Vehicle> findByRegistrationNumberIgnoreCase(String registrationNumber);

	boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);

	List<Vehicle> findByStatus(VehicleStatus status);

	long countByStatus(VehicleStatus status);

	@Query("""
			SELECT v FROM Vehicle v
			WHERE (:vehicleType IS NULL OR v.vehicleType = :vehicleType)
			  AND (:status IS NULL OR v.status = :status)
			  AND (:search = '' OR LOWER(v.registrationNumber) LIKE :search
			       OR LOWER(COALESCE(v.brand, '')) LIKE :search
			       OR LOWER(COALESCE(v.model, '')) LIKE :search)
			""")
	Page<Vehicle> searchVehicles(
			@Param("vehicleType") VehicleType vehicleType,
			@Param("status") VehicleStatus status,
			@Param("search") String search,
			Pageable pageable);

	@Query("""
			SELECT v FROM Vehicle v
			WHERE (v.insuranceExpiryDate IS NOT NULL AND v.insuranceExpiryDate <= :threshold)
			   OR (v.fitnessCertificateExpiryDate IS NOT NULL AND v.fitnessCertificateExpiryDate <= :threshold)
			   OR (v.pollutionCertificateExpiryDate IS NOT NULL AND v.pollutionCertificateExpiryDate <= :threshold)
			""")
	List<Vehicle> findWithDocumentsExpiringBy(@Param("threshold") LocalDate threshold);
}
