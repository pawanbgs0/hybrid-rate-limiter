package com.example.ratelimiter.core.snapshot;

import java.util.List;

import com.example.ratelimiter.autoconfigure.rule.RateLimiterRuleConfig;

public record RateLimiterRuleSnapshot(
        List<RateLimiterRuleConfig> rules, boolean enabled) {

    public RateLimiterRuleSnapshot {
        if (rules == null || rules.isEmpty()) {
            throw new IllegalArgumentException("rules must not be null or empty");
        }
        rules = List.copyOf(rules);
    }
}
