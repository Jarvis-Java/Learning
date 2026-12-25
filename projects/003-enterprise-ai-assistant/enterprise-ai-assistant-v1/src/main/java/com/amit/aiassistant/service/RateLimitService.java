package com.amit.aiassistant.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Process-local token bucket for protecting expensive AI endpoints.
 * Use a shared gateway/Redis limiter when running multiple application replicas.
 */
@Service
public class RateLimitService {
    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final int capacity;
    private final double refillPerSecond;

    public RateLimitService(
            @Value("${app.limits.requests-per-minute:20}") int requestsPerMinute) {
        if (requestsPerMinute < 1) {
            throw new IllegalArgumentException("requests-per-minute must be positive");
        }
        this.capacity = requestsPerMinute;
        this.refillPerSecond = requestsPerMinute / 60.0;
    }

    public void acquire(String principal, String operation) {
        if (principal == null || principal.isBlank()) {
            throw new IllegalArgumentException("Authenticated principal is required");
        }
        String key = principal + ":" + operation;
        Bucket bucket = buckets.computeIfAbsent(key, ignored -> new Bucket(capacity));
        synchronized (bucket) {
            long now = System.nanoTime();
            double elapsedSeconds = Math.max(0, now - bucket.lastRefillNanos) / 1_000_000_000.0;
            bucket.tokens = Math.min(capacity, bucket.tokens + elapsedSeconds * refillPerSecond);
            bucket.lastRefillNanos = now;
            if (bucket.tokens < 1.0) {
                throw new RateLimitExceededException("AI request rate limit exceeded; retry shortly");
            }
            bucket.tokens -= 1.0;
        }
    }

    int trackedBuckets() {
        return buckets.size();
    }

    private static final class Bucket {
        private double tokens;
        private long lastRefillNanos = System.nanoTime();
        private Bucket(int capacity) { this.tokens = capacity; }
    }

    public static class RateLimitExceededException extends RuntimeException {
        public RateLimitExceededException(String message) { super(message); }
    }
}
