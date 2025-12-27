package com.example.ratelimiter.core.impl;

import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;

import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Slf4j
public class InMemoryTokenBucketRateLimiter implements RateLimiter {

    private final RuntimeRateLimiterConfig runtimeConfig;
    private final ConcurrentMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();

    public InMemoryTokenBucketRateLimiter(RuntimeRateLimiterConfig runtimeConfig) {
        this.runtimeConfig = runtimeConfig;
    }

    @Override
    public boolean isAllowed(RateLimitScope scope) {

        RateLimiterConfigSnapshot config = runtimeConfig.snapshot();

        if (!config.enabled()) {
            return true;
        }

        log.info("Using InMemoryTokenBucketRateLimiter");

        long now = System.currentTimeMillis();
        String key = scope.ruleName() + ":" + scope.resolvedKey();

        TokenBucket bucket = buckets.computeIfAbsent(
            key,
            k -> new TokenBucket(config.capacity(), now)
        );

        synchronized (bucket) {

            refill(bucket, now, config);

            // Enforce capacity change immediately
            if (bucket.tokens > config.capacity()) {
                bucket.tokens = config.capacity();
            }

            if (bucket.tokens >= 1.0) {
                bucket.tokens -= 1.0;
                return true;
            }

            return false;
        }
    }

    private void refill(
            TokenBucket bucket,
            long now,
            RateLimiterConfigSnapshot config) {

        long elapsedMillis = now - bucket.lastRefillTime;
        if (elapsedMillis <= 0) return;

        double tokensToAdd =
            elapsedMillis * config.refillRatePerMiliSecond();

        bucket.tokens = Math.min(
            config.capacity(),
            bucket.tokens + tokensToAdd
        );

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

