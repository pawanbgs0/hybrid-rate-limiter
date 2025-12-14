package com.example.ratelimiter.core.impl;

import com.example.ratelimiter.core.RateLimiter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryTokenBucketRateLimiterTest {

    @Test
    void doesNotAllowMoreThanCapacity() {
        int capacity = 5;
        double refillRatePerSecond = 1.0; // 1 token per second

        RateLimiter limiter = new InMemoryTokenBucketRateLimiter(
                capacity,
                refillRatePerSecond
        );

        int allowed = 0;
        for (int i = 0; i < 10; i++) {
            if (limiter.isAllowed("user-capacity")) {
                allowed++;
            }
        }

        // Only initial capacity should be allowed immediately
        assertEquals(capacity, allowed,
                "Should only allow up to bucket capacity immediately");
    }

    @Test
    void allowsRefillAfterTimePasses() throws InterruptedException {
        int capacity = 1;
        double refillRatePerSecond = 1.0; // 1 token per second
        long waitTimeMs = 1100; // slightly more than 1 second

        RateLimiter limiter = new InMemoryTokenBucketRateLimiter(
                capacity,
                refillRatePerSecond
        );

        // Consume first token
        assertTrue(limiter.isAllowed("user-refill"),
                "First request should be allowed");

        // Bucket is empty now
        assertTrue(!limiter.isAllowed("user-refill"),
                "Second request immediately should be blocked");

        // Wait for refill
        Thread.sleep(waitTimeMs);

        // Token should be refilled
        assertTrue(limiter.isAllowed("user-refill"),
                "Token should be refilled after wait");
    }

    @Test
    void multipleUsersHaveSeparateBuckets() throws InterruptedException {
        int capacity = 2;
        double refillRatePerSecond = 1.0;

        RateLimiter limiter = new InMemoryTokenBucketRateLimiter(
                capacity,
                refillRatePerSecond
        );

        String user1 = "alice";
        String user2 = "bob";

        // Both users should have full capacity initially
        assertTrue(limiter.isAllowed(user1));
        assertTrue(limiter.isAllowed(user1));
        assertTrue(!limiter.isAllowed(user1));

        assertTrue(limiter.isAllowed(user2));
        assertTrue(limiter.isAllowed(user2));
        assertTrue(!limiter.isAllowed(user2));
    }
}
