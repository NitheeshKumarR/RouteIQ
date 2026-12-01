package com.logistics.routeiq.dispatch.repository;

import com.logistics.routeiq.dispatch.entity.DispatchAuditLogEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DispatchAuditLogRepository extends JpaRepository<DispatchAuditLogEntity, Long> {
	List<DispatchAuditLogEntity> findTop30ByOrderByCreatedAtDesc();
}
