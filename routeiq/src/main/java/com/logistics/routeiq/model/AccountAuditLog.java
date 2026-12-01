package com.logistics.routeiq.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Administrative & security audit log for Member 1 account, driver, and vehicle changes.
 */
@Entity
@Table(name = "account_audit_logs", indexes = {
		@Index(name = "idx_audit_entity", columnList = "entityType, entityId"),
		@Index(name = "idx_audit_created", columnList = "createdAt")
})
public class AccountAuditLog {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column
	private Long actorUserId;

	@Column(nullable = false, length = 100)
	private String actorUsername;

	@Column(nullable = false, length = 60)
	private String action;

	@Column(nullable = false, length = 40)
	private String entityType;

	@Column
	private Long entityId;

	@Column(length = 1000)
	private String details;

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();

	protected AccountAuditLog() {}

	public AccountAuditLog(Long actorUserId, String actorUsername, String action,
			String entityType, Long entityId, String details) {
		this.actorUserId = actorUserId;
		this.actorUsername = actorUsername;
		this.action = action;
		this.entityType = entityType;
		this.entityId = entityId;
		this.details = details;
	}

	public Long getId() { return id; }
	public Long getActorUserId() { return actorUserId; }
	public String getActorUsername() { return actorUsername; }
	public String getAction() { return action; }
	public String getEntityType() { return entityType; }
	public Long getEntityId() { return entityId; }
	public String getDetails() { return details; }
	public LocalDateTime getCreatedAt() { return createdAt; }
}
