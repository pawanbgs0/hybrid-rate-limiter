package com.example.ratelimiter.core.impl;

import com.example.ratelimiter.config.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.vocabulary.RateLimitResult;

import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;

@Slf4j
public class InMemoryTokenBucketRateLimiter implements RateLimiter {

    private final RuntimeRateLimiterConfig runtimeConfig;
    private final RateLimiterMetrics metrics;
    private final ConcurrentMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();

    public InMemoryTokenBucketRateLimiter(RuntimeRateLimiterConfig runtimeConfig, RateLimiterMetrics metrics) {
        this.runtimeConfig = runtimeConfig;
        this.metrics = metrics;
    }

    @Override
    public boolean isAllowed(RateLimitScope scope) {

        RateLimiterConfigSnapshot config = runtimeConfig.snapshot();

        if (!config.enabled()) {
            return true;
        }

        log.debug("Using InMemoryTokenBucketRateLimiter");
        long start = System.nanoTime();
        boolean allowed = false;

        try {

            long now = System.currentTimeMillis();
            String key = scope.ruleName() + ":" + scope.resolvedKey();

            TokenBucket bucket = buckets.computeIfAbsent(
                    key,
                    k -> new TokenBucket(config.capacity(), now));

            synchronized (bucket) {

                refill(bucket, now, config);

                // Enforce capacity change immediately
                if (bucket.tokens > config.capacity()) {
                    bucket.tokens = config.capacity();
                }

                allowed = bucket.tokens >= 1.0;

                if (allowed) {
                    bucket.tokens -= 1.0;
                }
            }

            return allowed;
        } finally {
            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            metrics.recordInMemoryLatency(RateLimiterAlgorithm.IN_MEMORY_TOKEN_BUCKET_STRING, durationMs);
            metrics.recordDecision(scope.ruleName(), RateLimiterAlgorithm.IN_MEMORY_TOKEN_BUCKET_STRING,
                    allowed ? RateLimitResult.ALLOWED : RateLimitResult.BLOCKED);
        }
    }

    private void refill(
            TokenBucket bucket,
            long now,
            RateLimiterConfigSnapshot config) {

        long elapsedMillis = now - bucket.lastRefillTime;
        if (elapsedMillis <= 0)
            return;

        double tokensToAdd = elapsedMillis * config.refillRatePerMiliSecond();

        bucket.tokens = Math.min(
                config.capacity(),
                bucket.tokens + tokensToAdd);

        bucket.lastRefillTime = now;
    }

    private static class TokenBucket {
        double tokens;
        long lastRefillTime;

        TokenBucket(int capacity, long now) {
            this.tokens = capacity;
            this.lastRefillTime = now;
        }
    }
}
