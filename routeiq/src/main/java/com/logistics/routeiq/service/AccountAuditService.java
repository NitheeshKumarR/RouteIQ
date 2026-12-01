package com.logistics.routeiq.service;

import com.logistics.routeiq.model.AccountAuditLog;
import com.logistics.routeiq.repository.AccountAuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountAuditService {

	private final AccountAuditLogRepository repository;

	public AccountAuditService(AccountAuditLogRepository repository) {
		this.repository = repository;
	}

	@Transactional
	public void log(Long actorUserId, String actorUsername, String action, String entityType, Long entityId, String details) {
		repository.save(new AccountAuditLog(
				actorUserId,
				actorUsername != null ? actorUsername : "SYSTEM",
				action,
				entityType,
				entityId,
				details));
	}

	public Page<AccountAuditLog> listLogs(String entityType, Pageable pageable) {
		if (entityType != null && !entityType.isBlank()) {
			return repository.findByEntityTypeOrderByCreatedAtDesc(entityType.trim().toUpperCase(), pageable);
		}
		return repository.findAllByOrderByCreatedAtDesc(pageable);
	}
}
