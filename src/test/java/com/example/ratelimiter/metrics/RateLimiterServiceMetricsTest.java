package com.example.ratelimiter.metrics;

import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.autoconfigure.constants.RuleName;
import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.engine.RateLimiterEngine;
import com.example.ratelimiter.core.service.RateLimiterService;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RateLimiterRuleSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterRule;
import com.example.ratelimiter.metrics.vocabulary.RateLimitStatus;

@ExtendWith(MockitoExtension.class)
class RateLimiterServiceMetricsTest {

    @Mock
    private RuntimeRateLimiterConfig globalConfig;

    @Mock
    private RuntimeRateLimiterRule ruleConfig;

    @Mock
    private RateLimiterEngine ruleEngine;

    @Mock
    private RateLimiterMetrics metrics;

    private RateLimiterService rateLimiterService;

    @BeforeEach
    void setup() {
        rateLimiterService = new RateLimiterService(
                mock(com.example.ratelimiter.core.RateLimiter.class), // globalLimiter
                mock(com.example.ratelimiter.core.impl.NoOpRateLimiter.class), // noOpLimiter
                ruleEngine,
                globalConfig,
                ruleConfig,
                metrics
        );
    }

    @Test
    void testMetricsUnderServiceUsage() {
        RateLimitContext ctx = new RateLimitContext(
                "principal-1",
                "127.0.0.1",
                "user-123",
                "/api/test",
                "GET"
        );

        RateLimiterConfigSnapshot globalSnapshot = new RateLimiterConfigSnapshot(
                100,
                1.0,
                60,
                100,
                RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW,
                true,
                false
        );
        when(globalConfig.snapshot()).thenReturn(globalSnapshot);

        RateLimiterRuleSnapshot ruleSnapshot = mock(RateLimiterRuleSnapshot.class);
        when(ruleSnapshot.enabled()).thenReturn(true);
        when(ruleConfig.snapshot()).thenReturn(ruleSnapshot);

        RateLimitDecision allowDecision = RateLimitDecision.allow(
                RuleName.GLOBAL.name(),
                RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW,
                100,
                99,
                System.currentTimeMillis() / 1000 + 60
        );
        when(ruleEngine.allow(ctx)).thenReturn(allowDecision);

        rateLimiterService.allow(ctx);

        verify(metrics).recordDecision(
                eq(RuleName.GLOBAL.name()),
                eq(RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW.name()),
                eq(RateLimitStatus.ALLOWED)
        );
    }
}
