package com.example.ratelimiter.core;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;

public record RateLimitDecision(
        boolean allowed,
        String ruleName,
        RateLimiterAlgorithm algorithm,
        long limit,
        long remaining,
        long resetEpochSeconds
) {

    public static RateLimitDecision allow(String ruleName, RateLimiterAlgorithm algorithm, long limit, long remaining, long resetEpochSeconds) {
        return new RateLimitDecision(true, ruleName, algorithm, limit, remaining, resetEpochSeconds);
    }

    public static RateLimitDecision block(String ruleName,
                                          RateLimiterAlgorithm algorithm,
                                          long limit,
                                          long remaining,
                                          long resetEpochSeconds) {
        return new RateLimitDecision(false, ruleName, algorithm, limit, remaining, resetEpochSeconds);
    }

    public long getRetryAfterSeconds(long nowEpochSeconds) {
        return Math.max(0, resetEpochSeconds - nowEpochSeconds);
    }
}
