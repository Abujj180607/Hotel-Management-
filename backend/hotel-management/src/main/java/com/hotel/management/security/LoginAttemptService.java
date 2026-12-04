package com.hotel.management.security;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class LoginAttemptService {

	private static final int MAX_ATTEMPTS = 5;
	private static final long LOCK_DURATION_SECONDS = 15 * 60;

	private final Map<String, AttemptRecord> attempts = new ConcurrentHashMap<>();

	public boolean isBlocked(String username) {
		if (username == null || username.isBlank()) {
			return false;
		}
		AttemptRecord record = attempts.get(username.trim().toLowerCase());
		if (record == null || record.lockedUntil() == null) {
			return false;
		}
		if (Instant.now().isAfter(record.lockedUntil())) {
			attempts.remove(username.trim().toLowerCase());
			return false;
		}
		return true;
	}

	public void recordFailure(String username) {
		if (username == null || username.isBlank()) {
			return;
		}
		String key = username.trim().toLowerCase();
		attempts.compute(key, (k, existing) -> {
			int nextCount = (existing == null ? 0 : existing.count()) + 1;
			Instant lockedUntil = nextCount >= MAX_ATTEMPTS
					? Instant.now().plusSeconds(LOCK_DURATION_SECONDS)
					: null;
			return new AttemptRecord(nextCount, lockedUntil);
		});
	}

	public void recordSuccess(String username) {
		if (username != null && !username.isBlank()) {
			attempts.remove(username.trim().toLowerCase());
		}
	}

	private record AttemptRecord(int count, Instant lockedUntil) {
	}
}
