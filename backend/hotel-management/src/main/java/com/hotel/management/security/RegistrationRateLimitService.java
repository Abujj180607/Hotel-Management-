package com.hotel.management.security;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class RegistrationRateLimitService {

	private static final int MAX_REGISTRATIONS_PER_WINDOW = 5;
	private static final long WINDOW_SECONDS = 15 * 60;

	private final Map<String, WindowRecord> records = new ConcurrentHashMap<>();

	public boolean isLimited(String clientKey) {
		if (clientKey == null || clientKey.isBlank()) {
			return false;
		}
		WindowRecord record = records.get(clientKey);
		if (record == null) {
			return false;
		}
		if (Instant.now().isAfter(record.windowStart().plusSeconds(WINDOW_SECONDS))) {
			records.remove(clientKey);
			return false;
		}
		return record.count() >= MAX_REGISTRATIONS_PER_WINDOW;
	}

	public void recordAttempt(String clientKey) {
		if (clientKey == null || clientKey.isBlank()) {
			return;
		}
		Instant now = Instant.now();
		records.compute(clientKey, (k, existing) -> {
			if (existing == null || now.isAfter(existing.windowStart().plusSeconds(WINDOW_SECONDS))) {
				return new WindowRecord(1, now);
			}
			return new WindowRecord(existing.count() + 1, existing.windowStart());
		});
	}

	private record WindowRecord(int count, Instant windowStart) {
	}
}
