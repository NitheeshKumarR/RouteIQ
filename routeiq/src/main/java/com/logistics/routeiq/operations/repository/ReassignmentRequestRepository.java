package com.logistics.routeiq.operations.repository;

import com.logistics.routeiq.operations.model.ReassignmentRequest;
import com.logistics.routeiq.operations.model.ReassignmentRequest.RequestStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReassignmentRequestRepository extends JpaRepository<ReassignmentRequest, Long> {
	List<ReassignmentRequest> findAllByOrderByCreatedAtDesc();
	List<ReassignmentRequest> findByStatusOrderByCreatedAtDesc(RequestStatus status);
	List<ReassignmentRequest> findByOriginalDriverIdOrProposedDriverIdOrderByCreatedAtDesc(Long originalDriverId, Long proposedDriverId);
	boolean existsByIncidentIdAndStatus(Long incidentId, RequestStatus status);
	boolean existsByOriginalAssignmentIdAndStatus(Long assignmentId, RequestStatus status);
	long countByStatus(RequestStatus status);
}
