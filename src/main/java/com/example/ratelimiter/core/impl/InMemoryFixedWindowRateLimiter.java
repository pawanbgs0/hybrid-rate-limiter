package com.example.ratelimiter.core.impl;

import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;

import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class InMemoryFixedWindowRateLimiter implements RateLimiter {

    private final RuntimeRateLimiterConfig runtimeConfig;
    private final ConcurrentHashMap<String, RequestData> requestMap = new ConcurrentHashMap<>();

    public InMemoryFixedWindowRateLimiter(RuntimeRateLimiterConfig runtimeConfig) {
        this.runtimeConfig = runtimeConfig;
    }

    @Override
    public boolean isAllowed(RateLimitScope scope) {

        RateLimiterConfigSnapshot config = runtimeConfig.snapshot();

        if (!config.enabled()) {
            return true;
        }

        log.info("Using InMemoryFixedWindowRateLimiter");

        long now = System.currentTimeMillis() / 1000;

        String key = scope.ruleName() + ":" + scope.resolvedKey();

        RequestData data = requestMap.computeIfAbsent(
            key,
            k -> new RequestData(now)
        );

        synchronized (data) {

            if (now - data.lastReset >= config.windowSeconds()) {
                data.lastReset = now;
                data.count = 0;
            }

            if (data.count >= config.maxRequests()) {
                return false;
            }

            data.count++;
            return true;
        }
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
