package com.example.ratelimiter.core.key.impl;

import org.springframework.stereotype.Component;

import com.example.ratelimiter.config.rule.RateLimiterRuleConfig;
import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.key.RateLimitKeyResolver;
import com.example.ratelimiter.core.key.RateLimitScope;

@Component
public class GlobalKeyResolver implements RateLimitKeyResolver {

    @Override
    public RateLimitScope resolve(
            RateLimitContext context,
            RateLimiterRuleConfig rule) {

        if (context.getIp() == null || context.getIp().isBlank()) {
            throw new IllegalArgumentException(
                "IP is required for GLOBAL rate limiting"
            );
        }

        return new RateLimitScope(
                rule.getName(),
                "global:" + context.getIp()
        );
    }
}