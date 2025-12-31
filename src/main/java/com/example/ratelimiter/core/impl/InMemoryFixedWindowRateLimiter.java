package com.example.ratelimiter.core.impl;

import com.example.ratelimiter.config.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.vocabulary.RateLimitResult;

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
    public boolean isAllowed(RateLimitScope scope) {

        RateLimiterConfigSnapshot config = runtimeConfig.snapshot();

        if (!config.enabled()) {
            return true;
        }

        log.debug("Using InMemoryFixedWindowRateLimiter");

        long start = System.nanoTime();
        boolean allowed = false;
        try {

            long now = System.currentTimeMillis() / 1000;

            String key = scope.ruleName() + ":" + scope.resolvedKey();

            RequestData data = requestMap.computeIfAbsent(
                    key,
                    k -> new RequestData(now));

            synchronized (data) {

                if (now - data.lastReset >= config.windowSeconds()) {
                    data.lastReset = now;
                    data.count = 0;
                }

                allowed = data.count < config.maxRequests();

                if (allowed)
                    data.count++;
            }
        } finally {
            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            metrics.recordInMemoryLatency(RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW_STRING, durationMs);
            metrics.recordDecision(scope.ruleName(), RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW_STRING,
                    allowed ? RateLimitResult.ALLOWED : RateLimitResult.BLOCKED);
        }
        return allowed;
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
