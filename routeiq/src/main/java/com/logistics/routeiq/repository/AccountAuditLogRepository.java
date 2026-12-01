package com.logistics.routeiq.repository;

import com.logistics.routeiq.model.AccountAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountAuditLogRepository extends JpaRepository<AccountAuditLog, Long> {
	Page<AccountAuditLog> findByEntityTypeOrderByCreatedAtDesc(String entityType, Pageable pageable);
	Page<AccountAuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
