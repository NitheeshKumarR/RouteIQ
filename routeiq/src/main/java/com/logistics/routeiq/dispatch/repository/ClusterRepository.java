package com.logistics.routeiq.dispatch.repository;

import com.logistics.routeiq.dispatch.entity.ClusterEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClusterRepository extends JpaRepository<ClusterEntity, Long> {
	Optional<ClusterEntity> findByClusterCode(String clusterCode);
	List<ClusterEntity> findAllByOrderByCreatedAtDesc();
	List<ClusterEntity> findByStatusInOrderByCreatedAtDesc(List<String> statuses);
	long countByStatusIn(List<String> statuses);
}
