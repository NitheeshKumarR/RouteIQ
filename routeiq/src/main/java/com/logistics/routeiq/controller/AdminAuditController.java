package com.logistics.routeiq.controller;

import com.logistics.routeiq.model.AccountAuditLog;
import com.logistics.routeiq.service.AccountAuditService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/audit-logs")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAuditController {

	private final AccountAuditService auditService;

	public AdminAuditController(AccountAuditService auditService) {
		this.auditService = auditService;
	}

	@GetMapping
	public Page<AccountAuditLog> list(
			@RequestParam(required = false) String entityType,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "30") int size) {
		return auditService.listLogs(entityType, PageRequest.of(page, Math.min(size, 100)));
	}
}
