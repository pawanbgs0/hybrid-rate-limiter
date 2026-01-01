package com.example.ratelimiter.metrics;

import com.example.ratelimiter.metrics.vocabulary.RateLimitErrorType;
import com.example.ratelimiter.metrics.vocabulary.RateLimitStatus;

public interface RateLimiterMetrics {

    void recordDecision(
            String ruleName,
            String algorithm,
            RateLimitStatus result
    );

    void recordRedisLatency(
            String algorithm,
            long durationMillis
    );

    void recordInMemoryLatency(
            String algorithm,
            long durationMillis
    );

    void recordError(
            String ruleName,
            String algorithm,
            RateLimitErrorType errorType
    );
}

