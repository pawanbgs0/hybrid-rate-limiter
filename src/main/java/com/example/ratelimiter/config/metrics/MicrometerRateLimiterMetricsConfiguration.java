package com.example.ratelimiter.config.metrics;

import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.micrometer.MicrometerRateLimiterMetrics;

import io.micrometer.core.instrument.MeterRegistry;

@Configuration
@ConditionalOnClass(MeterRegistry.class)
public class MicrometerRateLimiterMetricsConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public RateLimiterMetrics rateLimiterMetrics(MeterRegistry registry) {
        return new MicrometerRateLimiterMetrics(registry);
    }
}

