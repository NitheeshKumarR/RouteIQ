package com.logistics.routeiq.dispatch.repository;

import com.logistics.routeiq.dispatch.entity.AssignmentParcelEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssignmentParcelRepository extends JpaRepository<AssignmentParcelEntity, Long> {
	List<AssignmentParcelEntity> findByAssignmentIdAndActiveTrue(Long assignmentId);
	List<AssignmentParcelEntity> findByAssignmentId(Long assignmentId);
	Optional<AssignmentParcelEntity> findByAssignmentIdAndParcelId(Long assignmentId, Long parcelId);
	boolean existsByParcelIdAndActiveTrueAndAssignmentStatusIn(Long parcelId, List<String> statuses);
}
