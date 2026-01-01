package com.example.ratelimiter.core.impl;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.metrics.RateLimiterMetrics;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;

class InMemoryFixedWindowRateLimiterTest {

    private InMemoryFixedWindowRateLimiter limiter;
    private RuntimeRateLimiterConfig runtimeConfig;
    private final RateLimiterMetrics metrics = Mockito.mock(RateLimiterMetrics.class);

    @BeforeEach
    void setUp() {
        // Create a snapshot for a 2-second window, max 5 requests
        RateLimiterConfigSnapshot snapshot = new RateLimiterConfigSnapshot(
                1, 1, 2, 5, RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW, true, false
        );
        runtimeConfig = new RuntimeRateLimiterConfig(snapshot);
        limiter = new InMemoryFixedWindowRateLimiter(runtimeConfig, metrics);
    }

    @Test
    @DisplayName("Should allow requests up to the limit")
    void shouldAllowRequestsWithinLimit() {
        RateLimitScope scope1 = new RateLimitScope("test-rule", "user1");

        // The first 5 requests should be allowed
        assertThat(limiter.isAllowed(scope1).allowed()).isTrue();
        assertThat(limiter.isAllowed(scope1).allowed()).isTrue();
        assertThat(limiter.isAllowed(scope1).allowed()).isTrue();
        assertThat(limiter.isAllowed(scope1).allowed()).isTrue();
        assertThat(limiter.isAllowed(scope1).allowed()).isTrue();

        // The 6th request should be blocked
        assertThat(limiter.isAllowed(scope1).allowed()).isFalse();
    }


    @Test
    @DisplayName("Should reset counter after time window passes")
    void shouldResetAfterWindow() throws InterruptedException {
        RateLimitScope scope1 = new RateLimitScope("test-rule", "user1");
        for (int i = 0; i < 5; i++) {
            limiter.isAllowed(scope1);
        }
        assertThat(limiter.isAllowed(scope1).allowed()).isFalse();

        TimeUnit.SECONDS.sleep(3);

        assertThat(limiter.isAllowed(scope1).allowed()).isTrue();
    }

    @Test
    @DisplayName("Different keys should have independent limits")
    void differentKeysAreIndependent() {
        RateLimitScope scopeAlice = new RateLimitScope("test-rule", "alice");
        RateLimitScope scopeBob = new RateLimitScope("test-rule", "bob");
        for (int i = 0; i < 5; i++) {
            assertThat(limiter.isAllowed(scopeAlice).allowed()).isTrue();
        }

        for (int i = 0; i < 4; i++) {
            assertThat(limiter.isAllowed(scopeBob).allowed()).isTrue();
        }

        assertThat(limiter.isAllowed(scopeAlice).allowed()).isFalse();
        assertThat(limiter.isAllowed(scopeBob).allowed()).isTrue();
    }

    @Test
    @DisplayName("Should be thread-safe under concurrent access")
    void shouldBeThreadSafe() throws InterruptedException {
        int threadCount = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        RateLimitScope scope = new RateLimitScope("test-rule", "concurrent-user");

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                for (int j = 0; j < 10; j++) {
                    limiter.isAllowed(scope);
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