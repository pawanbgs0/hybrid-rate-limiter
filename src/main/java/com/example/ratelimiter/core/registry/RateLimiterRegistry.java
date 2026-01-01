package com.example.ratelimiter.core.registry;

import java.util.Map;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.vocabulary.RateLimitErrorType;

public class RateLimiterRegistry {

    private final Map<RateLimiterAlgorithm, RateLimiter> limiters;
    private final RateLimiterMetrics metrics;

    public RateLimiterRegistry(
            RateLimiter fixedWindow,
            RateLimiter tokenBucket,
            RateLimiter redisTokenBucket,
            RateLimiter NoOp,
            RateLimiterMetrics metrics
    ) {
        this.metrics = metrics;
        this.limiters = Map.of(
                RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW, fixedWindow,
                RateLimiterAlgorithm.IN_MEMORY_TOKEN_BUCKET, tokenBucket,
                RateLimiterAlgorithm.REDIS_TOKEN_BUCKET, redisTokenBucket,
                RateLimiterAlgorithm.NO_OP, NoOp
        );
    }

    public RateLimiter get(RateLimiterAlgorithm algorithm) {
        RateLimiter limiter = limiters.get(algorithm);
        if (limiter == null) {
            metrics.recordError(
                "REGISTRY",
                algorithm.name(),
                RateLimitErrorType.UNKNOWN_ALGORITHM
            );
            throw new IllegalStateException("No limiter for algorithm " + algorithm);
        }
        return limiter;
    }
}
