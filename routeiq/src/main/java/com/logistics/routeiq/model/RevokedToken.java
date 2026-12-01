package com.logistics.routeiq.model;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Persists revoked JWT token IDs (jti) until their natural expiration.
 */
@Entity
@Table(name = "revoked_tokens", indexes = {
		@Index(name = "idx_revoked_jti", columnList = "jti", unique = true),
		@Index(name = "idx_revoked_exp", columnList = "expiresAt")
})
public class RevokedToken {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 100)
	private String jti;

	@Column(nullable = false)
	private Instant expiresAt;

	@Column(nullable = false, updatable = false)
	private Instant revokedAt = Instant.now();

	protected RevokedToken() {}

	public RevokedToken(String jti, Instant expiresAt) {
		this.jti = jti;
		this.expiresAt = expiresAt;
	}

	public Long getId() { return id; }
	public String getJti() { return jti; }
	public Instant getExpiresAt() { return expiresAt; }
	public Instant getRevokedAt() { return revokedAt; }
}
