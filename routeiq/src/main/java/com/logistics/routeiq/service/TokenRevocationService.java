package com.logistics.routeiq.service;

import com.logistics.routeiq.config.JwtTokenProvider;
import com.logistics.routeiq.model.RevokedToken;
import com.logistics.routeiq.repository.RevokedTokenRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tracks logged-out / invalidated JWT tokens until expiration.
 */
@Service
public class TokenRevocationService {

	private final RevokedTokenRepository revokedTokenRepository;
	private final JwtTokenProvider jwtTokenProvider;

	public TokenRevocationService(RevokedTokenRepository revokedTokenRepository, JwtTokenProvider jwtTokenProvider) {
		this.revokedTokenRepository = revokedTokenRepository;
		this.jwtTokenProvider = jwtTokenProvider;
	}

	@Transactional
	public void revokeToken(String token) {
		if (token == null || token.isBlank() || !jwtTokenProvider.validateToken(token)) {
			return;
		}
		String jti = jwtTokenProvider.getJtiFromToken(token);
		if (jti != null && !revokedTokenRepository.existsByJti(jti)) {
			Instant exp = jwtTokenProvider.getExpirationFromToken(token);
			revokedTokenRepository.save(new RevokedToken(jti, exp != null ? exp : Instant.now().plusSeconds(86400)));
		}
		revokedTokenRepository.deleteByExpiresAtBefore(Instant.now());
	}

	public boolean isRevoked(String token) {
		if (token == null || token.isBlank()) {
			return false;
		}
		String jti = jwtTokenProvider.getJtiFromToken(token);
		return jti != null && revokedTokenRepository.existsByJti(jti);
	}
}
