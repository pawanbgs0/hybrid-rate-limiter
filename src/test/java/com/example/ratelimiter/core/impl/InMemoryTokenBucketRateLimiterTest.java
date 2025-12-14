package com.example.ratelimiter.core.impl;

import com.example.ratelimiter.core.RateLimiter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryTokenBucketRateLimiterTest {

    @Test
    void doesNotAllowMoreThanCapacity() {
        int capacity = 5;
        double refillRatePerSecond = 1.0;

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

        assertEquals(capacity, allowed,
                "Should only allow up to bucket capacity immediately");
    }

    @Test
    void allowsRefillAfterTimePasses() throws InterruptedException {
        int capacity = 1;
        double refillRatePerSecond = 1.0; 
        long waitTimeMs = 1100;

        RateLimiter limiter = new InMemoryTokenBucketRateLimiter(
                capacity,
                refillRatePerSecond
        );

        assertTrue(limiter.isAllowed("user-refill"),
                "First request should be allowed");

        assertTrue(!limiter.isAllowed("user-refill"),
                "Second request immediately should be blocked");

        Thread.sleep(waitTimeMs);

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

        assertTrue(limiter.isAllowed(user1));
        assertTrue(limiter.isAllowed(user1));
        assertTrue(!limiter.isAllowed(user1));

        assertTrue(limiter.isAllowed(user2));
        assertTrue(limiter.isAllowed(user2));
        assertTrue(!limiter.isAllowed(user2));
    }
}
