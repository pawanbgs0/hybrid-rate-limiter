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
    public RateLimitDecision isAllowed(RateLimitScope scope) {

        RateLimiterConfigSnapshot config = runtimeConfig.snapshot();
        RateLimitDecision decision = RateLimitDecision.allow(RateLimiterRuleName.NO_OP_STRING, RateLimiterAlgorithm.NO_OP, 0, 0, System.currentTimeMillis() / 1000);

        if (!config.enabled()) {
            long nowSec = System.currentTimeMillis() / 1000;
            return RateLimitDecision.allow(RateLimiterRuleName.NO_OP_STRING, RateLimiterAlgorithm.NO_OP, config.capacity(), config.capacity(), nowSec + 60);
        }

        log.debug("Using InMemoryTokenBucketRateLimiter");
        long start = System.nanoTime();

        try {

            long nowMs = System.currentTimeMillis();
            String key = scope.ruleName() + ":" + scope.resolvedKey();

            TokenBucket bucket = buckets.computeIfAbsent(key, k -> new TokenBucket(config.capacity(), nowMs));

            synchronized (bucket) {
                refill(bucket, nowMs, config);

                // Enforce capacity
                if (bucket.tokens > config.capacity()) {
                    bucket.tokens = config.capacity();
                }

                boolean allowed = bucket.tokens >= 1.0;

                if (allowed) {
                    bucket.tokens -= 1.0;
                }

                long remaining = (long) Math.floor(bucket.tokens);
                long resetEpochSeconds = nowMs / 1000 + (long) Math.ceil((1.0 - bucket.tokens) / config.refillRatePerMiliSecond() * 0.001);

                decision = allowed
                        ? RateLimitDecision.allow(scope.ruleName(), RateLimiterAlgorithm.IN_MEMORY_TOKEN_BUCKET, config.capacity(), remaining, resetEpochSeconds)
                        : RateLimitDecision.block(scope.ruleName(), RateLimiterAlgorithm.IN_MEMORY_TOKEN_BUCKET,
                                config.capacity(), remaining, resetEpochSeconds);
            }

        } finally {
            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            metrics.recordInMemoryLatency(RateLimiterAlgorithm.IN_MEMORY_TOKEN_BUCKET_STRING, durationMs);
            metrics.recordDecision(scope.ruleName(),
                    RateLimiterAlgorithm.IN_MEMORY_TOKEN_BUCKET_STRING,
                    decision.allowed() ? RateLimitStatus.ALLOWED : RateLimitStatus.BLOCKED);
        }

        return decision;
    }

    private void refill(TokenBucket bucket, long nowMs, RateLimiterConfigSnapshot config) {
        long elapsedMillis = nowMs - bucket.lastRefillTime;
        if (elapsedMillis <= 0) return;

        double tokensToAdd = elapsedMillis * config.refillRatePerMiliSecond();
        bucket.tokens = Math.min(config.capacity(), bucket.tokens + tokensToAdd);
        bucket.lastRefillTime = nowMs;
    }

    private static class TokenBucket {
        double tokens;
        long lastRefillTime;

        TokenBucket(int capacity, long nowMs) {
            this.tokens = capacity;
            this.lastRefillTime = nowMs;
        }
    }
}
