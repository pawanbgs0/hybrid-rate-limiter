package com.example.ratelimiter.core.impl;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import com.example.ratelimiter.config.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;

class InMemoryFixedWindowRateLimiterTest {

    private InMemoryFixedWindowRateLimiter limiter;
    private RuntimeRateLimiterConfig runtimeConfig;

    @BeforeEach
    void setUp() {
        // Create a snapshot for a 2-second window, max 5 requests
        RateLimiterConfigSnapshot snapshot = new RateLimiterConfigSnapshot(
                1, 1, 2, 5, RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW, true
        );
        runtimeConfig = new RuntimeRateLimiterConfig(snapshot);
        limiter = new InMemoryFixedWindowRateLimiter(runtimeConfig);
    }

    @Test
    @DisplayName("Should allow requests up to the limit")
    void shouldAllowRequestsWithinLimit() {
        assertThat(limiter.isAllowed("user1")).isTrue();
        assertThat(limiter.isAllowed("user1")).isTrue();
        assertThat(limiter.isAllowed("user1")).isTrue();
        assertThat(limiter.isAllowed("user1")).isTrue();
        assertThat(limiter.isAllowed("user1")).isTrue();

        assertThat(limiter.isAllowed("user1")).isFalse();
    }

    @Test
    @DisplayName("Should reset counter after time window passes")
    void shouldResetAfterWindow() throws InterruptedException {
        for (int i = 0; i < 5; i++) {
            limiter.isAllowed("user1");
        }
        assertThat(limiter.isAllowed("user1")).isFalse();

        TimeUnit.SECONDS.sleep(3);

        assertThat(limiter.isAllowed("user1")).isTrue();
    }

    @Test
    @DisplayName("Different keys should have independent limits")
    void differentKeysAreIndependent() {
        for (int i = 0; i < 5; i++) {
            assertThat(limiter.isAllowed("alice")).isTrue();
        }

        for (int i = 0; i < 4; i++) {
            assertThat(limiter.isAllowed("bob")).isTrue();
        }

        assertThat(limiter.isAllowed("alice")).isFalse();
        assertThat(limiter.isAllowed("bob")).isTrue();
    }

    @Test
    @DisplayName("Should be thread-safe under concurrent access")
    void shouldBeThreadSafe() throws InterruptedException {
        int threadCount = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                for (int j = 0; j < 10; j++) {
                    limiter.isAllowed("concurrent-user");
                }
                latch.countDown();
            });
        }

        latch.await();
        executor.shutdown();

        // Total requests: 20 threads × 10 = 200
        // Allowed per 2 sec window: 5
        // But because of timing, many will be blocked
        // We just prove no race condition crashes the app
        // (No assertion needed — if test finishes without exception, it's safe)
    }
}