package com.example.ratelimiter.core.impl;

import com.example.ratelimiter.config.constants.RateLimiterAlgorithm;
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
                    true));

    private final DynamicRateLimiter rateLimiter = new DynamicRateLimiter(
            runtimeConfig,
            fixedWindow,
            tokenBucket,
            redisTokenBucket,
            metrics);

    @Test
    void delegatesToCorrectLimiter() {
        RateLimitScope scope = new RateLimitScope("test-rule", "test-key");
        when(redisTokenBucket.isAllowed(scope)).thenReturn(true);

        assertTrue(rateLimiter.isAllowed(scope));

        verify(redisTokenBucket, times(1)).isAllowed(scope);
        verify(fixedWindow, never()).isAllowed(any());
        verify(tokenBucket, never()).isAllowed(any());
    }


    @ParameterizedTest
    @EnumSource(RateLimiterAlgorithm.class)
    void delegatesToCorrectLimiter_Parametrized(RateLimiterAlgorithm algorithm) {
        RateLimitScope scope = new RateLimitScope("test-rule", "test-key");

        reset(fixedWindow, tokenBucket, redisTokenBucket);

        RateLimiterConfigSnapshot newSnapshot = new RateLimiterConfigSnapshot(
                5, 1, 5, 10, algorithm, true);
        runtimeConfig.update(newSnapshot);

        switch (algorithm) {
            case IN_MEMORY_FIXED_WINDOW -> when(fixedWindow.isAllowed(scope)).thenReturn(true);
            case IN_MEMORY_TOKEN_BUCKET -> when(tokenBucket.isAllowed(scope)).thenReturn(true);
            case REDIS_TOKEN_BUCKET -> when(redisTokenBucket.isAllowed(scope)).thenReturn(true);
            case NO_OP -> {
            }
        }

        boolean allowed = rateLimiter.isAllowed(scope);
        assertTrue(allowed, "Algorithm " + algorithm + " should allow request");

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
