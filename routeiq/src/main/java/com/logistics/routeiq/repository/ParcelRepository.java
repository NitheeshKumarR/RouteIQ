package com.logistics.routeiq.repository;

import com.logistics.routeiq.entity.Parcel;
import com.logistics.routeiq.entity.ParcelStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * ParcelRepository – all parcel data access lives here.
 *
 * Key design decisions for your presentation:
 *  - Customer-scoped queries always pass customerId so the database enforces
 *    ownership; we never rely on matching recipient names.
 *  - Admin queries use a single JPQL query with optional filters so paging
 *    works correctly against the full table.
 */
@Repository
public interface ParcelRepository extends JpaRepository<Parcel, Long> {

    // ── Customer-owned queries ───────────────────────────────────────────────

    /** All parcels for one customer, most recent first. */
    Page<Parcel> findByCustomerIdOrderByCreatedAtDesc(Long customerId, Pageable pageable);

    /** Customer lookup by tracking ID – used for the public tracking endpoint. */
    Optional<Parcel> findByTrackingId(String trackingId);

    /** Verify tracking ID uniqueness before saving. */
    boolean existsByTrackingId(String trackingId);

    // ── Admin / search queries ───────────────────────────────────────────────

    /**
     * Full-text admin search across tracking ID, recipient name and city.
     * Optional status filter – pass null to skip.
     *
     * Dhuvarakesh (Member 3) calls this to get unassigned parcels by status.
     */
    @Query("""
        SELECT p FROM Parcel p
        WHERE (:status IS NULL OR p.status = :status)
          AND (:query  IS NULL OR LOWER(p.trackingId)    LIKE LOWER(CONCAT('%', :query, '%'))
                               OR LOWER(p.recipientName) LIKE LOWER(CONCAT('%', :query, '%'))
                               OR LOWER(p.deliveryCity)  LIKE LOWER(CONCAT('%', :query, '%')))
        ORDER BY p.createdAt DESC
        """)
    Page<Parcel> adminSearch(
            @Param("status") ParcelStatus status,
            @Param("query")  String query,
            Pageable pageable);

    /** Count parcels per status for a customer – used by analytics summary. */
    long countByCustomerIdAndStatus(Long customerId, ParcelStatus status);
}
