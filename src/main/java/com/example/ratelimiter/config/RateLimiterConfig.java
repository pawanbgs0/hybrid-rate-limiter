package com.example.ratelimiter.config;

import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.impl.InMemoryRateLimiter;
import com.example.ratelimiter.core.impl.NoOpRateLimiter;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Configuration
@EnableConfigurationProperties(RateLimiterProperties.class)
public class RateLimiterConfig {

    private final RateLimiterProperties properties;

    public RateLimiterConfig (RateLimiterProperties properties) {
        this.properties = properties;
    }

    @Bean
    public RateLimiter rateLimiter() {

        properties.displayProperties();


        if (properties.isEnabled() == false) {
            log.info("Rate limiter is disabled.");
            return new NoOpRateLimiter();
        }

        log.info("Rate Limiter is Enabled.");
        return new InMemoryRateLimiter(
            properties.getWindowSeconds(), 
            properties.getMaxRequests()
        );
    }
}