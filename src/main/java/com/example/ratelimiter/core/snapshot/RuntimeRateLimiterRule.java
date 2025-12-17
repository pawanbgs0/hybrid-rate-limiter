package com.example.ratelimiter.core.snapshot;

public class RuntimeRateLimiterRule {

    private volatile RateLimiterRuleSnapshot currentSnapshot;

    public RuntimeRateLimiterRule(RateLimiterRuleSnapshot initialSnapshot) {
        this.currentSnapshot = initialSnapshot;
    }

    public RateLimiterRuleSnapshot snapshot() {
        return currentSnapshot;
    }

    public void update(RateLimiterRuleSnapshot newSnapshot) {
        this.currentSnapshot = newSnapshot; // atomic swap
    }
}

