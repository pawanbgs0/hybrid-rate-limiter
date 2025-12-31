package com.example.ratelimiter.core.impl;

import java.util.concurrent.TimeUnit;

import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.vocabulary.RateLimitResult;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DynamicRateLimiter implements RateLimiter {

    private final RuntimeRateLimiterConfig runtimeConfig;

    private final RateLimiter fixedWindow;
    private final RateLimiter tokenBucket;
    private final RateLimiter redisTokenBucket;
    private final RateLimiterMetrics metrics;

    @Override
    public boolean isAllowed(RateLimitScope scope) {

        long start = System.nanoTime();
        boolean allowed = false;
        try {

            RateLimiterConfigSnapshot config = runtimeConfig.snapshot();

            if (!config.enabled()) {
                return true;
            }

            if (config.algorithm() == null) {
                throw new IllegalStateException("Rate limiter algorithm is null");
            }

            allowed = switch (config.algorithm()) {
                case IN_MEMORY_FIXED_WINDOW -> fixedWindow.isAllowed(scope);
                case IN_MEMORY_TOKEN_BUCKET -> tokenBucket.isAllowed(scope);
                case REDIS_TOKEN_BUCKET -> redisTokenBucket.isAllowed(scope);
                case NO_OP -> true;
            };

        } finally {
            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            metrics.recordInMemoryLatency("DYNAMIC_RATE_LIMITER", durationMs);
            metrics.recordDecision(scope.ruleName(), runtimeConfig.snapshot().algorithm().name(),
                    allowed ? RateLimitResult.ALLOWED : RateLimitResult.BLOCKED);
        }

        return allowed;
    }
}
