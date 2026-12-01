package com.logistics.routeiq.operations.repository;

import com.logistics.routeiq.operations.model.DeliveryEvent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryEventRepository extends JpaRepository<DeliveryEvent, Long> {
	List<DeliveryEvent> findByDriverIdOrderByEventTimeDescIdDesc(Long driverId);
	List<DeliveryEvent> findTop50ByOrderByEventTimeDescIdDesc();
}
