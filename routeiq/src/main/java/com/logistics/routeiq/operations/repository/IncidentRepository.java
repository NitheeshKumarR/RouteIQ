package com.logistics.routeiq.operations.repository;

import com.logistics.routeiq.operations.model.Incident;
import com.logistics.routeiq.operations.model.Incident.IncidentSeverity;
import com.logistics.routeiq.operations.model.Incident.IncidentStatus;
import com.logistics.routeiq.operations.model.Incident.IncidentType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IncidentRepository extends JpaRepository<Incident, Long> {
	List<Incident> findByDriverIdOrderByCreatedAtDesc(Long driverId);
	List<Incident> findByStatusInOrderByPriorityScoreDescCreatedAtDesc(List<IncidentStatus> statuses);
	long countByStatusIn(List<IncidentStatus> statuses);

	@Query("""
			SELECT i FROM Incident i
			WHERE (:status IS NULL OR i.status = :status)
			  AND (:severity IS NULL OR i.severity = :severity)
			  AND (:type IS NULL OR i.incidentType = :type)
			ORDER BY i.priorityScore DESC, i.createdAt DESC
			""")
	List<Incident> searchIncidents(
			@Param("status") IncidentStatus status,
			@Param("severity") IncidentSeverity severity,
			@Param("type") IncidentType type);
}
