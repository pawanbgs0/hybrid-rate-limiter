package com.example.ratelimiter.core.impl;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.autoconfigure.constants.RateLimiterRuleName;
import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.vocabulary.RateLimitStatus;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class InMemoryFixedWindowRateLimiter implements RateLimiter {

    private final RuntimeRateLimiterConfig runtimeConfig;
    private final RateLimiterMetrics metrics;
    private final ConcurrentHashMap<String, RequestData> requestMap = new ConcurrentHashMap<>();

    public InMemoryFixedWindowRateLimiter(RuntimeRateLimiterConfig runtimeConfig, RateLimiterMetrics metrics) {
        this.runtimeConfig = runtimeConfig;
        this.metrics = metrics;
    }

    @Override
    public RateLimitDecision isAllowed(RateLimitScope scope) {

        RateLimiterConfigSnapshot config = runtimeConfig.snapshot();
        RateLimitDecision decision = RateLimitDecision.allow(RateLimiterRuleName.NO_OP_STRING,
                RateLimiterAlgorithm.NO_OP, 0, 0, System.currentTimeMillis() / 1000);

        if (!config.enabled()) {
            long nowSec = System.currentTimeMillis() / 1000;
            return RateLimitDecision.allow(RateLimiterRuleName.NO_OP_STRING, RateLimiterAlgorithm.NO_OP,
                    config.maxRequests(), config.maxRequests(), nowSec + config.windowSeconds());
        }

        log.debug("Using InMemoryFixedWindowRateLimiter");

        long start = System.nanoTime();

        try {
            long now = System.currentTimeMillis() / 1000;
            String key = scope.ruleName() + ":" + scope.resolvedKey();

            RequestData data = requestMap.computeIfAbsent(key, k -> new RequestData(now));

            synchronized (data) {
                if (now - data.lastReset >= config.windowSeconds()) {
                    data.lastReset = now;
                    data.count = 0;
                }

                boolean allowed = data.count < config.maxRequests();
                if (allowed)
                    data.count++;

                long remaining = Math.max(0, config.maxRequests() - data.count);
                long resetEpochSeconds = data.lastReset + config.windowSeconds();

                decision = allowed
                        ? RateLimitDecision.allow(scope.ruleName(), RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW,
                                config.maxRequests(), remaining, resetEpochSeconds)
                        : RateLimitDecision.block(scope.ruleName(), RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW,
                                config.maxRequests(), remaining, resetEpochSeconds);
            }

        } finally {
            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            metrics.recordInMemoryLatency(RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW_STRING, durationMs);
            metrics.recordDecision(scope.ruleName(),
                    RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW_STRING,
                    decision.allowed() ? RateLimitStatus.ALLOWED : RateLimitStatus.BLOCKED);
        }

        return decision;
    }

    private static class RequestData {
        long lastReset;
        int count;

        RequestData(long lastReset) {
            this.lastReset = lastReset;
            this.count = 0;
        }
    }
}
