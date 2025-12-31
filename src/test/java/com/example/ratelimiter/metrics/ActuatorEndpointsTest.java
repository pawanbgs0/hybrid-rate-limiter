package com.example.ratelimiter.metrics;

import com.example.ratelimiter.config.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.config.constants.RuleName;
import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.engine.RateLimiterEngine;
import com.example.ratelimiter.core.impl.NoOpRateLimiter;
import com.example.ratelimiter.core.service.RateLimiterService;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterRule;
import com.example.ratelimiter.metrics.micrometer.MicrometerRateLimiterMetrics;
import com.example.ratelimiter.metrics.vocabulary.RateLimitResult;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ActuatorEndpointsTest {

    private RateLimiterService rateLimiterService;
    private RateLimiterEngine ruleEngine;
    private RuntimeRateLimiterConfig globalConfig;
    private RuntimeRateLimiterRule ruleConfig;
    private MicrometerRateLimiterMetrics metrics;

    @BeforeEach
    void setup() {
        // metrics (real, in-memory)
        metrics = spy(new MicrometerRateLimiterMetrics(new SimpleMeterRegistry()));

        // mocks
        ruleEngine = Mockito.mock(RateLimiterEngine.class);
        globalConfig = Mockito.mock(RuntimeRateLimiterConfig.class);
        ruleConfig = Mockito.mock(RuntimeRateLimiterRule.class);

        RateLimiter globalLimiter = Mockito.mock(RateLimiter.class);
        NoOpRateLimiter noOpLimiter = Mockito.mock(NoOpRateLimiter.class);

        // snapshots
        var globalSnapshot =
                Mockito.mock(com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot.class);
        when(globalSnapshot.enabled()).thenReturn(true);
        when(globalSnapshot.algorithm()).thenReturn(RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW);

        var ruleSnapshot =
                Mockito.mock(com.example.ratelimiter.core.snapshot.RateLimiterRuleSnapshot.class);
        when(ruleSnapshot.enabled()).thenReturn(true);

        when(globalConfig.snapshot()).thenReturn(globalSnapshot);
        when(ruleConfig.snapshot()).thenReturn(ruleSnapshot);

        rateLimiterService = new RateLimiterService(
                globalLimiter,
                noOpLimiter,
                ruleEngine,
                globalConfig,
                ruleConfig,
                metrics
        );
    }

    @Test
    void specificRateLimiterMetricShouldExist() {
        RateLimitContext ctx = new RateLimitContext(
                "principal-1",
                "127.0.0.1",
                "user-1",
                "/api/test",
                "GET"
        );

        when(ruleEngine.allow(ctx)).thenReturn(
                new RateLimitDecision(
                        true,
                        RuleName.GLOBAL.name(),
                        RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW
                )
        );

        rateLimiterService.allow(ctx);

        verify(metrics).recordDecision(
                RuleName.GLOBAL.name(),
                RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW.name(),
                RateLimitResult.ALLOWED
        );
    }
}
