package com.logistics.routeiq.dispatch.repository;

import com.logistics.routeiq.dispatch.entity.RouteStopEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RouteStopRepository extends JpaRepository<RouteStopEntity, Long> {
	List<RouteStopEntity> findByRouteIdOrderByStopOrderAsc(Long routeId);
	Optional<RouteStopEntity> findByRouteIdAndParcelId(Long routeId, Long parcelId);
	List<RouteStopEntity> findByParcelId(Long parcelId);
}
