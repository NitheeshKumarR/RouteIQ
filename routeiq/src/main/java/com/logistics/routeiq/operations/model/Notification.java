package com.logistics.routeiq.operations.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notifications", indexes = {
		@Index(name = "idx_notif_recipient_read", columnList = "recipientUserId, isRead, createdAt")
})
public class Notification {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** Target user ID (0L = built-in admin account). */
	@Column(nullable = false)
	private Long recipientUserId;

	@Column(nullable = false, length = 150)
	private String title;

	@Column(nullable = false, length = 1000)
	private String message;

	@Column(nullable = false, length = 40)
	private String category;

	@Column(nullable = false, length = 20)
	private String severity = "INFO";

	@Column(length = 40)
	private String relatedEntityType;

	@Column
	private Long relatedEntityId;

	@Column(length = 80)
	private String targetRoute;

	@Column(name = "is_read", nullable = false)
	private boolean read = false;

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();

	protected Notification() {}

	public Notification(Long recipientUserId, String title, String message, String category,
			String severity, String relatedEntityType, Long relatedEntityId, String targetRoute) {
		this.recipientUserId = recipientUserId;
		this.title = title;
		this.message = message;
		this.category = category;
		this.severity = severity;
		this.relatedEntityType = relatedEntityType;
		this.relatedEntityId = relatedEntityId;
		this.targetRoute = targetRoute;
	}

	public Long getId() { return id; }
	public Long getRecipientUserId() { return recipientUserId; }
	public String getTitle() { return title; }
	public String getMessage() { return message; }
	public String getCategory() { return category; }
	public String getSeverity() { return severity; }
	public String getRelatedEntityType() { return relatedEntityType; }
	public Long getRelatedEntityId() { return relatedEntityId; }
	public String getTargetRoute() { return targetRoute; }
	public boolean isRead() { return read; }
	public void setRead(boolean read) { this.read = read; }
	public LocalDateTime getCreatedAt() { return createdAt; }
}
