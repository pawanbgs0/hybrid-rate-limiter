package com.example.ratelimiter.core.impl;

import com.example.ratelimiter.core.RateLimiter;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class InMemoryFixedWindowRateLimiter implements RateLimiter {
    private final int windowSeconds;
    private final int maxRequests;
    private final ConcurrentHashMap<String, RequestData> requestMap = new ConcurrentHashMap<>();

    public InMemoryFixedWindowRateLimiter(int windowSeconds, int maxRequests) {
        this.windowSeconds = windowSeconds;
        this.maxRequests = maxRequests;
    }

    @Override
    public boolean isAllowed(String key) {
        log.info("Calling rate limiter with windowSeconds: " + windowSeconds + " and maxRequests: " + maxRequests);
        long now = System.currentTimeMillis() / 1000;
        log.info("Calling rate limiter at: " + now);
        RequestData data = requestMap.getOrDefault(key, new RequestData(now, new AtomicInteger(0)));
        data.display_data();

        if (now - data.lastReset >= windowSeconds) {
            data.lastReset = now;
            data.count.set(0);
        }

        if (data.count.get() >= maxRequests) {
            return false;
        }

        data.count.incrementAndGet();
        requestMap.put(key, data);
        return true;
    }

    private static class RequestData {
        long lastReset;
        AtomicInteger count;

        RequestData(long lastReset, AtomicInteger count) {
            this.lastReset = lastReset;
            this.count = count;
        }

        void display_data() {
            log.info("latestReset: " + lastReset);
            log.info("count: " + count);
        }
    }
}