package com.logistics.routeiq.parcel.repository;

import com.logistics.routeiq.parcel.model.Parcel;
import com.logistics.routeiq.parcel.model.Parcel.ParcelStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ParcelRepository extends JpaRepository<Parcel, Long> {

	Optional<Parcel> findByTrackingNumberIgnoreCase(String trackingNumber);

	boolean existsByTrackingNumber(String trackingNumber);

	List<Parcel> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

	List<Parcel> findByCurrentAssignmentId(Long assignmentId);

	List<Parcel> findByStatusOrderByCreatedAtAsc(ParcelStatus status);

	long countByStatus(ParcelStatus status);

	long countByCustomerId(Long customerId);

	long countByCustomerIdAndStatus(Long customerId, ParcelStatus status);

	@Query(
			value = """
					SELECT p FROM Parcel p JOIN FETCH p.deliveryAddress a
					WHERE (:customerId IS NULL OR p.customerId = :customerId)
					  AND (:status IS NULL OR p.status = :status)
					  AND (:search = '' OR LOWER(p.trackingNumber) LIKE :search
					       OR LOWER(COALESCE(p.recipientName, '')) LIKE :search
					       OR LOWER(COALESCE(a.city, '')) LIKE :search
					       OR LOWER(COALESCE(p.description, '')) LIKE :search)
					""",
			countQuery = """
					SELECT COUNT(p) FROM Parcel p JOIN p.deliveryAddress a
					WHERE (:customerId IS NULL OR p.customerId = :customerId)
					  AND (:status IS NULL OR p.status = :status)
					  AND (:search = '' OR LOWER(p.trackingNumber) LIKE :search
					       OR LOWER(COALESCE(p.recipientName, '')) LIKE :search
					       OR LOWER(COALESCE(a.city, '')) LIKE :search
					       OR LOWER(COALESCE(p.description, '')) LIKE :search)
					""")
	Page<Parcel> searchParcels(
			@Param("customerId") Long customerId,
			@Param("status") ParcelStatus status,
			@Param("search") String search,
			Pageable pageable);

	@Query("SELECT p FROM Parcel p JOIN FETCH p.deliveryAddress")
	List<Parcel> findAllWithAddress();

	@Query("SELECT MAX(p.trackingNumber) FROM Parcel p WHERE p.trackingNumber LIKE :prefix")
	Optional<String> findMaxTrackingNumberWithPrefix(@Param("prefix") String prefix);

	@Query("""
			SELECT p FROM Parcel p JOIN FETCH p.deliveryAddress a
			WHERE p.status = com.logistics.routeiq.parcel.model.Parcel.ParcelStatus.CREATED
			  AND p.currentAssignmentId IS NULL
			""")
	List<Parcel> findUnassignedCreatedParcels();
}
