package com.logistics.routeiq.dispatch.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "dispatch_audit_logs", indexes = {
		@Index(name = "idx_dispatch_audit_created", columnList = "createdAt")
})
public class DispatchAuditLogEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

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

	protected DispatchAuditLogEntity() {}

	public DispatchAuditLogEntity(String actorUsername, String action, String entityType, Long entityId, String details) {
		this.actorUsername = actorUsername != null ? actorUsername : "SYSTEM";
		this.action = action;
		this.entityType = entityType;
		this.entityId = entityId;
		this.details = details;
	}

	public Long getId() { return id; }
	public String getActorUsername() { return actorUsername; }
	public String getAction() { return action; }
	public String getEntityType() { return entityType; }
	public Long getEntityId() { return entityId; }
	public String getDetails() { return details; }
	public LocalDateTime getCreatedAt() { return createdAt; }
}
