package com.logistics.routeiq.service;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * Sliding-window rate limiter for authentication endpoints (login / password reset).
 */
@Service
public class LoginAttemptService {

	private static final int MAX_ATTEMPTS = 15;
	private static final long WINDOW_SECONDS = 300;
	private final Map<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();

	public boolean isBlocked(String key) {
		if (key == null || key.isBlank()) return false;
		Deque<Instant> queue = attempts.get(key.toLowerCase());
		if (queue == null) return false;
		prune(queue);
		return queue.size() >= MAX_ATTEMPTS;
	}

	public void recordFailure(String key) {
		if (key == null || key.isBlank()) return;
		Deque<Instant> queue = attempts.computeIfAbsent(key.toLowerCase(), k -> new ArrayDeque<>());
		synchronized (queue) {
			prune(queue);
			queue.addLast(Instant.now());
		}
	}

	public void clear(String key) {
		if (key != null) {
			attempts.remove(key.toLowerCase());
		}
	}

	private void prune(Deque<Instant> queue) {
		Instant cutoff = Instant.now().minusSeconds(WINDOW_SECONDS);
		synchronized (queue) {
			while (!queue.isEmpty() && queue.peekFirst().isBefore(cutoff)) {
				queue.pollFirst();
			}
		}
	}
}
