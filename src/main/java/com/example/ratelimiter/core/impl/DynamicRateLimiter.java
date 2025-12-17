package com.example.ratelimiter.core.impl;

import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DynamicRateLimiter implements RateLimiter {

    private final RuntimeRateLimiterConfig runtimeConfig;

    private final RateLimiter fixedWindow;
    private final RateLimiter tokenBucket;
    private final RateLimiter redisTokenBucket;

    @Override
    public boolean isAllowed(String key) {

        RateLimiterConfigSnapshot config = runtimeConfig.snapshot();

        if (!config.enabled()) {
            return true;
        }

        if (config.algorithm() == null) {
            throw new IllegalStateException("Rate limiter algorithm is null");
        }

        return switch (config.algorithm()) {
            case IN_MEMORY_FIXED_WINDOW -> fixedWindow.isAllowed(key);
            case IN_MEMORY_TOKEN_BUCKET -> tokenBucket.isAllowed(key);
            case REDIS_TOKEN_BUCKET -> redisTokenBucket.isAllowed(key);
        };
    }
}
