package com.example.ratelimiter.core.snapshot;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public record RateLimiterConfigSnapshot(
    int capacity,
    double refillRatePerMiliSecond, // Changed from refillRatePerSecond
    int windowSeconds,
    int maxRequests,
    RateLimiterAlgorithm algorithm,
    boolean enabled,
    boolean failOpen
) {

    public RateLimiterConfigSnapshot {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be > 0");
        }

        if (refillRatePerMiliSecond <= 0) {
            throw new IllegalArgumentException("refillRatePerSecond must be > 0");
        }

        if (windowSeconds < 0) {
            throw new IllegalArgumentException("windowSeconds must be >= 0");
        }

        if (maxRequests < 0) {
            throw new IllegalArgumentException("maxRequests must be >= 0");
        }

        if (algorithm == null) {
            throw new IllegalArgumentException("algorithm must not be null");
        }
    }
}

