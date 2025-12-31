package com.example.ratelimiter.core;

import com.example.ratelimiter.config.constants.RateLimiterAlgorithm;

public record RateLimitDecision(
    boolean allowed,
    String ruleName,
    RateLimiterAlgorithm algorithm
) {

    public static RateLimitDecision allow() {
        return new RateLimitDecision(true, null, null);
    }

    public static RateLimitDecision block(String ruleName, RateLimiterAlgorithm algorithm) {
        return new RateLimitDecision(false, ruleName, algorithm);
    }
}
