package com.logistics.routeiq.repository;

import com.logistics.routeiq.model.Driver;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DriverRepository extends JpaRepository<Driver, Long> {

	Optional<Driver> findByUserId(Long userId);

	Optional<Driver> findByUserUsernameIgnoreCase(String username);

	List<Driver> findByApprovalStatusOrderByCreatedAtDesc(String approvalStatus);

	List<Driver> findByApprovalStatusAndStatusAndUserEnabledTrue(String approvalStatus, String status);

	long countByApprovalStatus(String approvalStatus);

	long countByApprovalStatusAndStatus(String approvalStatus, String status);

	@Query("""
			SELECT d FROM Driver d JOIN d.user u
			WHERE (:approvalStatus = '' OR UPPER(d.approvalStatus) = :approvalStatus)
			  AND (:availability = '' OR UPPER(d.status) = :availability)
			  AND (:search = '' OR LOWER(u.username) LIKE :search
			       OR LOWER(u.email) LIKE :search
			       OR LOWER(COALESCE(u.displayName, '')) LIKE :search
			       OR LOWER(COALESCE(d.licenseNumber, '')) LIKE :search)
			""")
	Page<Driver> searchDrivers(
			@Param("approvalStatus") String approvalStatus,
			@Param("availability") String availability,
			@Param("search") String search,
			Pageable pageable);
}
