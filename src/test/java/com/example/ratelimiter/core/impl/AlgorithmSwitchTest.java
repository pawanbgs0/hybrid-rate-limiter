package com.example.ratelimiter.core.impl;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.impl.redis.RedisTokenBucketRateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.metrics.RateLimiterMetrics;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.reset;

class DynamicRateLimiterTest {

    private final InMemoryFixedWindowRateLimiter fixedWindow = mock(InMemoryFixedWindowRateLimiter.class);
    private final InMemoryTokenBucketRateLimiter tokenBucket = mock(InMemoryTokenBucketRateLimiter.class);
    private final RedisTokenBucketRateLimiter redisTokenBucket = mock(RedisTokenBucketRateLimiter.class);
    private final RateLimiterMetrics metrics = mock(RateLimiterMetrics.class);

    private final RuntimeRateLimiterConfig runtimeConfig = new RuntimeRateLimiterConfig(
            new RateLimiterConfigSnapshot(
                    5,
                    1,
                    5,
                    10,
                    RateLimiterAlgorithm.REDIS_TOKEN_BUCKET,
                    true,
                    false));

    private final DynamicRateLimiter rateLimiter = new DynamicRateLimiter(
            runtimeConfig,
            fixedWindow,
            tokenBucket,
            redisTokenBucket,
            metrics);

    @Test
    void delegatesToCorrectLimiter() {
        RateLimitScope scope = new RateLimitScope("test-rule", "test-key");

        // Mock to return a RateLimitDecision instead of boolean
        RateLimitDecision allowedDecision = RateLimitDecision.allow("test-rule",
                RateLimiterAlgorithm.REDIS_TOKEN_BUCKET, 5, 4, System.currentTimeMillis() / 1000);
        when(redisTokenBucket.isAllowed(scope)).thenReturn(allowedDecision);

        RateLimitDecision decision = rateLimiter.isAllowed(scope);

        assertTrue(decision.allowed());

        verify(redisTokenBucket, times(1)).isAllowed(scope);
        verify(fixedWindow, never()).isAllowed(any());
        verify(tokenBucket, never()).isAllowed(any());
    }

    @ParameterizedTest
    @EnumSource(RateLimiterAlgorithm.class)
    void delegatesToCorrectLimiter_Parametrized(RateLimiterAlgorithm algorithm) {
        RateLimitScope scope = new RateLimitScope("test-rule", "test-key");

        // Reset mocks
        reset(fixedWindow, tokenBucket, redisTokenBucket);

        // Update runtime config to use current algorithm
        RateLimiterConfigSnapshot newSnapshot = new RateLimiterConfigSnapshot(
                5, 1, 5, 10, algorithm, true, false);
        runtimeConfig.update(newSnapshot);

        // Prepare mock responses
        RateLimitDecision allowedDecision = RateLimitDecision.allow("test-rule", algorithm, 5, 4,
                System.currentTimeMillis() / 1000);
        switch (algorithm) {
            case IN_MEMORY_FIXED_WINDOW -> when(fixedWindow.isAllowed(scope)).thenReturn(allowedDecision);
            case IN_MEMORY_TOKEN_BUCKET -> when(tokenBucket.isAllowed(scope)).thenReturn(allowedDecision);
            case REDIS_TOKEN_BUCKET -> when(redisTokenBucket.isAllowed(scope)).thenReturn(allowedDecision);
            case NO_OP -> {
                /* no-op, nothing to mock */ }
        }

        // Call the rate limiter
        RateLimitDecision decision = rateLimiter.isAllowed(scope);
        assertTrue(decision.allowed(), "Algorithm " + algorithm + " should allow request");

        // Verify delegation
        if (algorithm == RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW) {
            verify(fixedWindow, times(1)).isAllowed(scope);
            verify(tokenBucket, never()).isAllowed(any());
            verify(redisTokenBucket, never()).isAllowed(any());
        } else if (algorithm == RateLimiterAlgorithm.IN_MEMORY_TOKEN_BUCKET) {
            verify(tokenBucket, times(1)).isAllowed(scope);
            verify(fixedWindow, never()).isAllowed(any());
            verify(redisTokenBucket, never()).isAllowed(any());
        } else if (algorithm == RateLimiterAlgorithm.REDIS_TOKEN_BUCKET) {
            verify(redisTokenBucket, times(1)).isAllowed(scope);
            verify(fixedWindow, never()).isAllowed(any());
            verify(tokenBucket, never()).isAllowed(any());
        }
    }
}
