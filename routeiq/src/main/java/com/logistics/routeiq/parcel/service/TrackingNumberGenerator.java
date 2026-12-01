package com.logistics.routeiq.parcel.service;

import com.logistics.routeiq.parcel.repository.ParcelRepository;
import java.time.Year;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

/**
 * Thread-safe generator for immutable tracking numbers in RIQ-YYYY-NNNNNN format.
 * Synchronizes initial seed from DB max suffix and verifies uniqueness against DB.
 */
@Component
public class TrackingNumberGenerator {

	private final ParcelRepository parcelRepository;
	private final AtomicLong counter = new AtomicLong(0);
	private volatile int seededYear = -1;

	public TrackingNumberGenerator(ParcelRepository parcelRepository) {
		this.parcelRepository = parcelRepository;
	}

	public synchronized String nextTrackingNumber() {
		int year = Year.now().getValue();
		String prefix = "RIQ-" + year + "-";
		if (seededYear != year) {
			long maxExisting = parcelRepository.findMaxTrackingNumberWithPrefix(prefix + "%")
					.map(tn -> parseSuffix(tn, prefix))
					.orElse(0L);
			counter.set(maxExisting);
			seededYear = year;
		}
		String candidate;
		do {
			long next = counter.incrementAndGet();
			candidate = String.format("%s%06d", prefix, next);
		} while (parcelRepository.existsByTrackingNumber(candidate));
		return candidate;
	}

	private long parseSuffix(String trackingNumber, String prefix) {
		try {
			if (trackingNumber != null && trackingNumber.startsWith(prefix)) {
				return Long.parseLong(trackingNumber.substring(prefix.length()));
			}
		} catch (NumberFormatException ignored) {
			// Fall back to 0 if legacy format exists
		}
		return 0L;
	}
}
