package com.example.ratelimiter.metrics;

import com.example.ratelimiter.metrics.vocabulary.RateLimitErrorType;
import com.example.ratelimiter.metrics.vocabulary.RateLimitResult;

public class NoOpRateLimiterMetrics implements RateLimiterMetrics {

    @Override
    public void recordDecision(String ruleName, String algorithm, RateLimitResult result) {
        // intentionally empty
    }

    @Override
    public void recordRedisLatency(String algorithm, long durationMillis) {
        // intentionally empty
    }

    @Override
    public void recordInMemoryLatency(String algorithm, long durationMillis) {
        // intentionally empty
    }

    @Override
    public void recordError(String ruleName, String algorithm, RateLimitErrorType errorType) {
        // intentionally empty
    }
}

