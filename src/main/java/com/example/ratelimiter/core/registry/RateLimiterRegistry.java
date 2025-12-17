package com.example.ratelimiter.core.registry;

import java.util.Map;

import com.example.ratelimiter.config.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.core.RateLimiter;

public class RateLimiterRegistry {

    private final Map<RateLimiterAlgorithm, RateLimiter> limiters;

    public RateLimiterRegistry(
            RateLimiter fixedWindow,
            RateLimiter tokenBucket,
            RateLimiter redisTokenBucket
    ) {
        this.limiters = Map.of(
                RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW, fixedWindow,
                RateLimiterAlgorithm.IN_MEMORY_TOKEN_BUCKET, tokenBucket,
                RateLimiterAlgorithm.REDIS_TOKEN_BUCKET, redisTokenBucket
        );
    }

    public RateLimiter get(RateLimiterAlgorithm algorithm) {
        RateLimiter limiter = limiters.get(algorithm);
        if (limiter == null) {
            throw new IllegalStateException("No limiter for algorithm " + algorithm);
        }
        return limiter;
    }
}
