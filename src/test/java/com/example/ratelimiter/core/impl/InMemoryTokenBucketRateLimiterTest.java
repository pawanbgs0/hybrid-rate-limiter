package com.example.ratelimiter.core.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.metrics.RateLimiterMetrics;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class InMemoryTokenBucketRateLimiterTest {

    private RuntimeRateLimiterConfig runtimeConfig;
    private RateLimiter limiter;
    private final RateLimiterMetrics metrics = Mockito.mock(RateLimiterMetrics.class);

    @BeforeEach
    void setUp() {
        // Capacity = 5
        // Refill rate = 1 token per second = 0.001 token per millisecond
        RateLimiterConfigSnapshot snapshot = new RateLimiterConfigSnapshot(
                5,
                1.0 / 1000.0, // tokens per millisecond
                0,
                0,
                RateLimiterAlgorithm.IN_MEMORY_TOKEN_BUCKET,
                true,
                false
        );

        runtimeConfig = new RuntimeRateLimiterConfig(snapshot);
        limiter = new InMemoryTokenBucketRateLimiter(runtimeConfig, metrics);
    }

    @Test
    @DisplayName("Should not allow more than capacity immediately")
    void doesNotAllowMoreThanCapacity() {
        int allowed = 0;
        RateLimitScope scope = new RateLimitScope("test-rule", "user-capacity");

        for (int i = 0; i < 10; i++) {
            if (limiter.isAllowed(scope).allowed()) {
                allowed++;
            }
        }

        assertEquals(5, allowed,
                "Should only allow up to bucket capacity immediately");
    }

    @Test
    @DisplayName("Should allow refill after some time passes")
    void allowsRefillAfterTimePasses() throws InterruptedException {
        String key = "user-refill";
        RateLimitScope scope = new RateLimitScope("test-rule", key);

        // Consume full bucket
        for (int i = 0; i < 5; i++) {
            assertTrue(limiter.isAllowed(scope).allowed(),
                    "Initial requests should be allowed");
        }

        // Bucket empty
        assertTrue(!limiter.isAllowed(scope).allowed(),
                "Request should be blocked when bucket is empty");

        // Wait > 1 second to refill at least 1 token
        Thread.sleep(1200);

        assertTrue(limiter.isAllowed(scope).allowed(),
                "Token should be refilled after sufficient wait");
    }

    @Test
    @DisplayName("Different users have independent buckets")
    void multipleUsersHaveSeparateBuckets() {
        String user1 = "alice";
        String user2 = "bob";
        RateLimitScope scope1 = new RateLimitScope("test-rule", user1);
        RateLimitScope scope2 = new RateLimitScope("test-rule", user2);

        for (int i = 0; i < 5; i++) {
            assertTrue(limiter.isAllowed(scope1).allowed());
            assertTrue(limiter.isAllowed(scope2).allowed());
        }

        assertTrue(!limiter.isAllowed(scope1).allowed());
        assertTrue(!limiter.isAllowed(scope2).allowed());
    }
}
