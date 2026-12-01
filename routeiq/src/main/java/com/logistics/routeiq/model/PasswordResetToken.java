package com.logistics.routeiq.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "password_reset_tokens", indexes = {
		@Index(name = "idx_prt_token", columnList = "tokenHash", unique = true)
})
public class PasswordResetToken {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@Column(nullable = false, unique = true, length = 128)
	private String tokenHash;

	@Column(nullable = false)
	private LocalDateTime expiresAt;

	@Column(nullable = false)
	private boolean used = false;

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();

	protected PasswordResetToken() {}

	public PasswordResetToken(User user, String tokenHash, LocalDateTime expiresAt) {
		this.user = user;
		this.tokenHash = tokenHash;
		this.expiresAt = expiresAt;
	}

	public Long getId() { return id; }
	public User getUser() { return user; }
	public String getTokenHash() { return tokenHash; }
	public LocalDateTime getExpiresAt() { return expiresAt; }
	public boolean isUsed() { return used; }
	public void setUsed(boolean used) { this.used = used; }
	public LocalDateTime getCreatedAt() { return createdAt; }
}
