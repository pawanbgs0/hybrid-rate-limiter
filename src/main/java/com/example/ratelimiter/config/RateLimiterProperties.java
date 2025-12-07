package com.example.ratelimiter.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@ConfigurationProperties(prefix = "rate.limiter")
public class RateLimiterProperties {

    private boolean enabled = true;
    private int windowSeconds = 60;
    private int maxRequests = 100;

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public int getWindowSeconds() { return windowSeconds; }
    public void setWindowSeconds(int windowSeconds) { this.windowSeconds = windowSeconds; }

    public int getMaxRequests() { return maxRequests; }
    public void setMaxRequests(int maxRequests) { this.maxRequests = maxRequests; }

    public void displayProperties() {
        log.info("Enabled: " + enabled);
        log.info("windowSeconds: " + windowSeconds);
        log.info("maxRequests: " + maxRequests);
    }
}
