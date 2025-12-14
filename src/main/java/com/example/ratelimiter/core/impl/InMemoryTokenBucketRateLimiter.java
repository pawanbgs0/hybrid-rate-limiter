package com.example.ratelimiter.core.impl;

import com.example.ratelimiter.core.RateLimiter;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class InMemoryTokenBucketRateLimiter implements RateLimiter {

    private final int capacity;
    private final double refillRatePerMillis;

    private final ConcurrentMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();

    public InMemoryTokenBucketRateLimiter(int capacity, double refillRatePerSecond) {
        this.capacity = capacity;
        this.refillRatePerMillis = refillRatePerSecond / 1000.0;
    }

    @Override
    public boolean isAllowed(String key) {
        long now = System.currentTimeMillis();

        TokenBucket bucket = buckets.computeIfAbsent(
            key,
            k -> new TokenBucket(capacity, now)
        );

        synchronized (bucket) {
            refill(bucket, now);

            if (bucket.tokens >= 1) {
                bucket.tokens -= 1;
                return true;
            }
            return false;
        }
    }

    private void refill(TokenBucket bucket, long now) {
        long elapsedMillis = now - bucket.lastRefillTime;
        if (elapsedMillis <= 0) return;

        double tokensToAdd = elapsedMillis * refillRatePerMillis;
        bucket.tokens = Math.min(capacity, bucket.tokens + tokensToAdd);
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

