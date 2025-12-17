package com.example.ratelimiter.core.snapshot;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;

@Data
@Slf4j
public class RuntimeRateLimiterConfig {

    private volatile RateLimiterConfigSnapshot snapshot;

    public RuntimeRateLimiterConfig(RateLimiterConfigSnapshot initial) {
        this.snapshot = initial;
    }

    public RateLimiterConfigSnapshot snapshot() {
        return snapshot;
    }

    public void update(RateLimiterConfigSnapshot newSnapshot) {
        this.snapshot = newSnapshot;
    }
}