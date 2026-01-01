package com.example.ratelimiter.core.impl;

import java.util.concurrent.TimeUnit;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.autoconfigure.constants.RateLimiterRuleName;
import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.vocabulary.RateLimitStatus;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DynamicRateLimiter implements RateLimiter {

    private final RuntimeRateLimiterConfig runtimeConfig;

    private final RateLimiter fixedWindow;
    private final RateLimiter tokenBucket;
    private final RateLimiter redisTokenBucket;
    private final RateLimiterMetrics metrics;

    @Override
    public RateLimitDecision isAllowed(RateLimitScope scope) {

        long start = System.nanoTime();
        RateLimitDecision decision = RateLimitDecision.allow(
                RateLimiterRuleName.NO_OP_STRING,
                RateLimiterAlgorithm.NO_OP,
                0,
                0,
                System.currentTimeMillis() / 1000);
        try {

            RateLimiterConfigSnapshot config = runtimeConfig.snapshot();

            if (!config.enabled()) {
                long nowSec = System.currentTimeMillis() / 1000;
                return RateLimitDecision.allow(RateLimiterRuleName.NO_OP_STRING, RateLimiterAlgorithm.NO_OP, 0, 0,
                        nowSec + 60);
            }

            if (config.algorithm() == null) {
                throw new IllegalStateException("Rate limiter algorithm is null");
            }

            decision = switch (config.algorithm()) {
                case IN_MEMORY_FIXED_WINDOW -> fixedWindow.isAllowed(scope);
                case IN_MEMORY_TOKEN_BUCKET -> tokenBucket.isAllowed(scope);
                case REDIS_TOKEN_BUCKET -> redisTokenBucket.isAllowed(scope);
                case NO_OP -> {
                    long nowSec = System.currentTimeMillis() / 1000;
                    yield RateLimitDecision.allow(RateLimiterRuleName.NO_OP_STRING, RateLimiterAlgorithm.NO_OP, 0, 0,
                            nowSec + 60);
                }
            };

        } finally {
            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            metrics.recordInMemoryLatency("DYNAMIC_RATE_LIMITER", durationMs);

            boolean allowedFlag = decision != null && decision.allowed();
            metrics.recordDecision(scope.ruleName(),
                    runtimeConfig.snapshot().algorithm().name(),
                    allowedFlag ? RateLimitStatus.ALLOWED : RateLimitStatus.BLOCKED);
        }

        return decision;
    }
}
