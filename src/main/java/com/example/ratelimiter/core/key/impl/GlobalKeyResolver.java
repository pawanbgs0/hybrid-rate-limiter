package com.example.ratelimiter.core.key.impl;

import org.springframework.stereotype.Component;

import com.example.ratelimiter.autoconfigure.constants.RuleName;
import com.example.ratelimiter.autoconfigure.rule.RateLimiterRuleConfig;
import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.key.RateLimitKeyResolver;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.vocabulary.RateLimitErrorType;

@Component
public class GlobalKeyResolver implements RateLimitKeyResolver {

    private final RateLimiterMetrics metrics;

    public GlobalKeyResolver(RateLimiterMetrics metrics) {
        this.metrics = metrics;
    }

    @Override
    public RateLimitScope resolve(
            RateLimitContext context,
            RateLimiterRuleConfig rule) {

        if (context.getIp() == null || context.getIp().isBlank()) {
            metrics.recordError(
                rule.getName(),
                rule.getAlgorithm().name(),
                RateLimitErrorType.KEY_RESOLUTION_ERROR
            );
            throw new IllegalArgumentException(
                "IP is required for GLOBAL rate limiting"
            );
        }

        return new RateLimitScope(
                rule.getName(),
                RuleName.GLOBAL.name().toLowerCase() + ":" + context.getIp()
        );
    }
}