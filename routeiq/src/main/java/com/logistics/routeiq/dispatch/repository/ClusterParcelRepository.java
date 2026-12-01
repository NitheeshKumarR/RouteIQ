package com.logistics.routeiq.dispatch.repository;

import com.logistics.routeiq.dispatch.entity.ClusterParcelEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClusterParcelRepository extends JpaRepository<ClusterParcelEntity, Long> {
	List<ClusterParcelEntity> findByClusterId(Long clusterId);

	@Query("""
			SELECT cp.parcel.id FROM ClusterParcelEntity cp
			WHERE cp.cluster.status IN :activeStatuses
			""")
	List<Long> findParcelIdsInClusterStatuses(@Param("activeStatuses") List<String> activeStatuses);

	void deleteByClusterId(Long clusterId);
}
