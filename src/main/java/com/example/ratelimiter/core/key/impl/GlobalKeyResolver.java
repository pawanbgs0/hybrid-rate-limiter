package com.example.ratelimiter.core.key.impl;

import org.springframework.stereotype.Component;

import com.example.ratelimiter.config.rule.RateLimiterRuleConfig;
import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.key.RateLimitKeyResolver;

@Component
public class GlobalKeyResolver implements RateLimitKeyResolver {

    @Override
    public String resolve(RateLimitContext context, RateLimiterRuleConfig rule) {
        if (context.getIp() == null || context.getIp().isBlank()) {
            throw new IllegalArgumentException("IP is required for GLOBAL rate limiting");
        }
        return "global:" + context.getIp();
    }
}
