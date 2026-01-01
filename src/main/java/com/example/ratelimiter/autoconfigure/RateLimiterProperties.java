package com.example.ratelimiter.autoconfigure;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.autoconfigure.constants.RateLimiterConfigConstants;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@ConfigurationProperties(prefix = RateLimiterConfigConstants.CONFIGURATION_KEY_PREFIX)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RateLimiterProperties {

    private boolean failOpen = false;
    private boolean enabled = true;
    private RateLimiterAlgorithm algorithm = RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW;

    private int windowSeconds = 60;
    private int maxRequests = 100;

    private int capacity = 100;
    private double refillRatePerSecond = 20;

    public void displayProperties() {
        log.debug("Enabled: " + enabled);
        log.debug("Algorithm: " + algorithm);
        log.debug("windowSeconds: " + windowSeconds);
        log.debug("maxRequests: " + maxRequests);
        log.debug("capacity: " + capacity);
        log.debug("refillRatePerSecond: " + refillRatePerSecond);
    }
}
