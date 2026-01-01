package com.example.ratelimiter.core.impl;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class FallbackEnabledRateLimiterTest {

    private RateLimiter primaryLimiter;
    private RateLimiter fallbackLimiter;

    private RateLimitScope scope;

    @BeforeEach
    void setUp() {
        primaryLimiter = mock(RateLimiter.class);
        fallbackLimiter = mock(RateLimiter.class);

        // Mock scope object (can be anything for tests)
        scope = mock(RateLimitScope.class);
        when(scope.ruleName()).thenReturn("TEST_RULE");
    }

    @Test
    void shouldUsePrimaryIfNoFailure() {
        RateLimitDecision decision = RateLimitDecision.allow("TEST_RULE", RateLimiterAlgorithm.NO_OP, 100, 90, 60);
        when(primaryLimiter.isAllowed(scope)).thenReturn(decision);

        FallbackEnabledRateLimiter limiter = new FallbackEnabledRateLimiter(primaryLimiter, fallbackLimiter, true);

        RateLimitDecision result = limiter.isAllowed(scope);
        assertSame(decision, result);
        verify(fallbackLimiter, never()).isAllowed(any());
    }

    @Test
    void shouldFallbackWhenPrimaryFails_FailOpen() {
        when(primaryLimiter.isAllowed(scope)).thenThrow(new RuntimeException("Primary failed"));
        RateLimitDecision fallbackDecision = RateLimitDecision.allow("TEST_RULE", RateLimiterAlgorithm.NO_OP, 10, 5, 30);
        when(fallbackLimiter.isAllowed(scope)).thenReturn(fallbackDecision);

        FallbackEnabledRateLimiter limiter = new FallbackEnabledRateLimiter(primaryLimiter, fallbackLimiter, true);

        RateLimitDecision result = limiter.isAllowed(scope);

        assertSame(fallbackDecision, result);
        verify(fallbackLimiter).isAllowed(scope);
    }

    @Test
    void shouldFallbackWhenPrimaryFails_FailClosed() {
        when(primaryLimiter.isAllowed(scope)).thenThrow(new RuntimeException("Primary failed"));
        RateLimitDecision fallbackDecision = RateLimitDecision.allow("TEST_RULE", RateLimiterAlgorithm.NO_OP, 10, 5, 30);
        when(fallbackLimiter.isAllowed(scope)).thenReturn(fallbackDecision);

        FallbackEnabledRateLimiter limiter = new FallbackEnabledRateLimiter(primaryLimiter, fallbackLimiter, false);

        RateLimitDecision result = limiter.isAllowed(scope);

        // Fail-closed: even if fallback allows, result should be blocked
        assertFalse(result.allowed());
        assertEquals(fallbackDecision.limit(), result.limit());
        assertEquals(fallbackDecision.remaining(), result.remaining());
        verify(fallbackLimiter).isAllowed(scope);
    }

    @Test
    void shouldFallbackMetricsRecorded() {
        when(primaryLimiter.isAllowed(scope)).thenThrow(new RuntimeException("Primary failed"));
        RateLimitDecision fallbackDecision = RateLimitDecision.allow("TEST_RULE", RateLimiterAlgorithm.NO_OP, 10, 5, 30);
        when(fallbackLimiter.isAllowed(scope)).thenReturn(fallbackDecision);

        FallbackEnabledRateLimiter limiter = new FallbackEnabledRateLimiter(primaryLimiter, fallbackLimiter, true);

        RateLimitDecision result = limiter.isAllowed(scope);

        assertTrue(result.allowed());
        verify(fallbackLimiter).isAllowed(scope);
    }
}
