package com.logistics.routeiq.dispatch.repository;

import com.logistics.routeiq.dispatch.entity.RouteEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RouteRepository extends JpaRepository<RouteEntity, Long> {
	List<RouteEntity> findByStatusNotOrderByCreatedAtDesc(String excludedStatus);
	List<RouteEntity> findAllByOrderByCreatedAtDesc();
	List<RouteEntity> findByAssignmentIdOrderByVersionNumberDesc(Long assignmentId);
	Optional<RouteEntity> findFirstByAssignmentIdAndStatusNotOrderByVersionNumberDesc(Long assignmentId, String excludedStatus);
}
