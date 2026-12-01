package com.logistics.routeiq.parcel.repository;

import com.logistics.routeiq.parcel.model.ParcelStatusHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParcelStatusHistoryRepository extends JpaRepository<ParcelStatusHistory, Long> {
	List<ParcelStatusHistory> findByParcelIdOrderByEventTimeAscIdAsc(Long parcelId);
	List<ParcelStatusHistory> findTop15ByParcelCustomerIdOrderByEventTimeDescIdDesc(Long customerId);
	boolean existsByIdempotencyKey(String idempotencyKey);
}
