package com.logistics.routeiq.dispatch.repository;

import com.logistics.routeiq.dispatch.entity.AssignmentEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssignmentRepository extends JpaRepository<AssignmentEntity, Long> {
	Optional<AssignmentEntity> findByAssignmentCode(String assignmentCode);
	List<AssignmentEntity> findAllByOrderByCreatedAtDesc();
	List<AssignmentEntity> findByDriverIdOrderByCreatedAtDesc(Long driverId);
	List<AssignmentEntity> findByDriverIdAndStatusIn(Long driverId, List<String> statuses);
	List<AssignmentEntity> findByVehicleIdAndStatusIn(Long vehicleId, List<String> statuses);
	List<AssignmentEntity> findByClusterIdAndStatusIn(Long clusterId, List<String> statuses);
	List<AssignmentEntity> findByStatusInOrderByCreatedAtDesc(List<String> statuses);
	long countByStatusIn(List<String> statuses);
	long countByStatus(String status);
}
