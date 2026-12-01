package com.logistics.routeiq.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Generates and validates JWT access tokens with unique token IDs (jti) for revocation support.
 */
@Component
public class JwtTokenProvider {

	private final SecretKey key;
	private final long expirationMs;

	public JwtTokenProvider(
			@Value("${routeiq.jwt.secret}") String secret,
			@Value("${routeiq.jwt.expiration-ms}") long expirationMs) {
		byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
		if (keyBytes.length < 32) {
			byte[] padded = new byte[32];
			System.arraycopy(keyBytes, 0, padded, 0, keyBytes.length);
			keyBytes = padded;
		}
		this.key = Keys.hmacShaKeyFor(keyBytes);
		this.expirationMs = expirationMs;
	}

	public String generateToken(Authentication authentication) {
		return buildToken(authentication.getName());
	}

	public String generateTokenForUser(String username) {
		return buildToken(username);
	}

	private String buildToken(String subject) {
		Date now = new Date();
		Date expiry = new Date(now.getTime() + expirationMs);
		return Jwts.builder()
				.id(UUID.randomUUID().toString())
				.subject(subject)
				.issuedAt(now)
				.expiration(expiry)
				.signWith(key)
				.compact();
	}

	public String getUsernameFromToken(String token) {
		return parseClaims(token).getSubject();
	}

	public String getJtiFromToken(String token) {
		try {
			return parseClaims(token).getId();
		} catch (JwtException | IllegalArgumentException e) {
			return null;
		}
	}

	public Instant getExpirationFromToken(String token) {
		try {
			Date exp = parseClaims(token).getExpiration();
			return exp != null ? exp.toInstant() : null;
		} catch (JwtException | IllegalArgumentException e) {
			return null;
		}
	}

	public boolean validateToken(String token) {
		try {
			parseClaims(token);
			return true;
		} catch (JwtException | IllegalArgumentException e) {
			return false;
		}
	}

	private Claims parseClaims(String token) {
		return Jwts.parser()
				.verifyWith(key)
				.build()
				.parseSignedClaims(token)
				.getPayload();
	}
}
