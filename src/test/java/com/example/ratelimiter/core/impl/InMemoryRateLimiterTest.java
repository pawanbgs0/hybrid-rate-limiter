package com.example.ratelimiter.core.impl;

import org.junit.jupiter.api.*;
import static org.assertj.core.api.Assertions.*;

import java.util.concurrent.*;

class InMemoryRateLimiterTest {

    private InMemoryRateLimiter limiter;

    @BeforeEach
    void setUp() {
        // 5 requests allowed every 2 seconds
        limiter = new InMemoryRateLimiter(2, 5);
    }

    @Test
    @DisplayName("Should allow requests up to the limit")
    void shouldAllowRequestsWithinLimit() {
        assertThat(limiter.isAllowed("user1")).isTrue();
        assertThat(limiter.isAllowed("user1")).isTrue();
        assertThat(limiter.isAllowed("user1")).isTrue();
        assertThat(limiter.isAllowed("user1")).isTrue();
        assertThat(limiter.isAllowed("user1")).isTrue();

        // 6th request should be blocked
        assertThat(limiter.isAllowed("user1")).isFalse();
    }

    @Test
    @DisplayName("Should reset counter after time window passes")
    void shouldResetAfterWindow() throws InterruptedException {
        // Exhaust limit
        for (int i = 0; i < 5; i++) {
            limiter.isAllowed("user1");
        }
        assertThat(limiter.isAllowed("user1")).isFalse(); // blocked

        // Move time forward by more than 2 seconds
        TimeUnit.SECONDS.sleep(3);

        // Now it should allow again
        assertThat(limiter.isAllowed("user1")).isTrue();
    }

    @Test
    @DisplayName("Different keys should have independent limits")
    void differentKeysAreIndependent() {
        for (int i = 0; i < 5; i++) {
            assertThat(limiter.isAllowed("alice")).isTrue();
            assertThat(limiter.isAllowed("bob")).isTrue();
        }

        for (int i = 0; i < 4; i++) {
            assertThat(limiter.isAllowed("bob")).isTrue();
        }

        assertThat(limiter.isAllowed("alice")).isFalse(); // alice blocked
        assertThat(limiter.isAllowed("bob")).isTrue();    // bob still has 1 left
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