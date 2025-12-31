package com.example.ratelimiter.config.metrics;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingClass;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.example.ratelimiter.metrics.NoOpRateLimiterMetrics;
import com.example.ratelimiter.metrics.RateLimiterMetrics;

@Configuration
@ConditionalOnMissingClass("io.micrometer.core.instrument.MeterRegistry")
public class NoOpRateLimiterMetricsConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public RateLimiterMetrics noOpRateLimiterMetrics() {
        return new NoOpRateLimiterMetrics();
    }
}