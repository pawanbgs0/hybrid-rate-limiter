package com.example.ratelimiter.autoconfigure.metrics;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.micrometer.MicrometerRateLimiterMetrics;

import io.micrometer.core.instrument.MeterRegistry;

@AutoConfiguration
@ConditionalOnClass(MeterRegistry.class)
public class MicrometerRateLimiterMetricsAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public RateLimiterMetrics rateLimiterMetrics(MeterRegistry registry) {
        return new MicrometerRateLimiterMetrics(registry);
    }
}

