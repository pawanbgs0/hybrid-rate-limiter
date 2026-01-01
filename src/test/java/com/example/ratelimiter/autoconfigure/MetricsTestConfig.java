package com.example.ratelimiter.autoconfigure;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.micrometer.MicrometerRateLimiterMetrics;

import io.micrometer.core.instrument.MeterRegistry;

@TestConfiguration
public class MetricsTestConfig {

    @Bean
    public RateLimiterMetrics rateLimiterMetrics(MeterRegistry registry) {
        return new MicrometerRateLimiterMetrics(registry);
    }
}
