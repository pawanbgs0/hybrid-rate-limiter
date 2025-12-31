package com.example.ratelimiter.metrics;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;

import com.example.ratelimiter.config.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.config.constants.RuleName;
import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.engine.RateLimiterEngine;
import com.example.ratelimiter.core.service.RateLimiterService;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RateLimiterRuleSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterRule;
import com.example.ratelimiter.metrics.vocabulary.RateLimitResult;

import io.micrometer.core.instrument.MeterRegistry;

import static com.example.ratelimiter.metrics.vocabulary.MetricNames.DECISIONS;
import static com.example.ratelimiter.metrics.vocabulary.MetricTags.*;

@SpringBootTest
class RateLimiterServiceMetricsTest {

    @Autowired
    private MeterRegistry meterRegistry;

    @Autowired
    private RateLimiterService rateLimiterService;

    @SpyBean
    private RateLimiterEngine ruleEngine;

    @MockBean
    private RuntimeRateLimiterConfig globalConfig;

    @MockBean
    private RuntimeRateLimiterRule ruleConfig;

    @Test
    void testMetricsUnderServiceUsage() {

        RateLimitContext ctx = new RateLimitContext(
                "principal-1",
                "127.0.0.1",
                "user-123",
                "/api/test",
                "GET"
        );

        RateLimiterConfigSnapshot globalSnapshot =
                new RateLimiterConfigSnapshot(
                        100,
                        1.0,
                        60,
                        100,
                        RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW,
                        true
                );

        when(globalConfig.snapshot()).thenReturn(globalSnapshot);

        RateLimiterRuleSnapshot ruleSnapshot = mock(RateLimiterRuleSnapshot.class);
        when(ruleSnapshot.enabled()).thenReturn(true);
        when(ruleConfig.snapshot()).thenReturn(ruleSnapshot);

        when(ruleEngine.allow(ctx)).thenReturn(
                new RateLimitDecision(
                        true,
                        RuleName.GLOBAL.name(),
                        RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW
                )
        );

        rateLimiterService.allow(ctx);

        double count = meterRegistry.counter(
                DECISIONS,
                RULE, RuleName.GLOBAL.name(),
                ALGORITHM, RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW.name(),
                RESULT, RateLimitResult.ALLOWED.name()
        ).count();

        assertTrue(count >= 1.0,
                "Expected ALLOWED metric counter to increment");
    }
}
