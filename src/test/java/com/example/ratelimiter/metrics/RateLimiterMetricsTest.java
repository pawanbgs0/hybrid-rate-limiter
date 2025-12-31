package com.example.ratelimiter.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.ratelimiter.metrics.micrometer.MicrometerRateLimiterMetrics;
import com.example.ratelimiter.metrics.vocabulary.RateLimitResult;

import static com.example.ratelimiter.metrics.vocabulary.MetricNames.DECISIONS;
import static com.example.ratelimiter.metrics.vocabulary.MetricTags.ALGORITHM;
import static com.example.ratelimiter.metrics.vocabulary.MetricTags.RESULT;
import static com.example.ratelimiter.metrics.vocabulary.MetricTags.RULE;
import static org.junit.jupiter.api.Assertions.assertEquals;

class RateLimiterMetricsTest {

    private MicrometerRateLimiterMetrics metrics;
    private MeterRegistry registry;

    @BeforeEach
    void setup() {
        registry = new SimpleMeterRegistry();
        metrics = new MicrometerRateLimiterMetrics(registry);
    }

    @Test
    void testMetricIncrementsCorrectly() {
        // when
        metrics.recordDecision("IP_LIMIT", "IN_MEMORY_FIXED_WINDOW", RateLimitResult.ALLOWED);
        metrics.recordDecision("IP_LIMIT", "IN_MEMORY_FIXED_WINDOW", RateLimitResult.BLOCKED);
        metrics.recordDecision("USER_ID_LIMIT", "REDIS_TOKEN_BUCKET", RateLimitResult.ALLOWED);

        // then
        double allowedCount = registry.counter(
                DECISIONS,
                RULE, "IP_LIMIT",
                ALGORITHM, "IN_MEMORY_FIXED_WINDOW",
                RESULT, "ALLOWED"
        ).count();

        double blockedCount = registry.counter(
                DECISIONS,
                RULE, "IP_LIMIT",
                ALGORITHM, "IN_MEMORY_FIXED_WINDOW",
                RESULT, "BLOCKED"
        ).count();

        double userAllowedCount = registry.counter(
                DECISIONS,
                RULE, "USER_ID_LIMIT",
                ALGORITHM, "REDIS_TOKEN_BUCKET",
                RESULT, "ALLOWED"
        ).count();

        assertEquals(1.0, allowedCount);
        assertEquals(1.0, blockedCount);
        assertEquals(1.0, userAllowedCount);
    }
}
