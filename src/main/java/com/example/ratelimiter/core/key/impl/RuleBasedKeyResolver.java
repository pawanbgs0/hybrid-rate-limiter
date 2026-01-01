package com.example.ratelimiter.core.key.impl;

import org.springframework.stereotype.Component;

import com.example.ratelimiter.autoconfigure.rule.RateLimiterRuleConfig;
import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.key.RateLimitKeyResolver;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.vocabulary.RateLimitErrorType;

import java.util.Objects;

@Component
public class RuleBasedKeyResolver implements RateLimitKeyResolver {

    private final RateLimiterMetrics metrics;

    public RuleBasedKeyResolver(RateLimiterMetrics metrics) {
        this.metrics = metrics;
    }

    @Override
    public RateLimitScope resolve(RateLimitContext ctx,
                                  RateLimiterRuleConfig rule) {

        Objects.requireNonNull(ctx, "RateLimitContext must not be null");
        Objects.requireNonNull(rule, "RateLimiterRuleConfig must not be null");

        try {
            String scopeId = switch (rule.getType()) {
                case USER -> {
                    if (ctx.getUserId() == null || ctx.getUserId().isBlank()) {
                        throw new IllegalArgumentException("User ID is required");
                    }
                    yield ctx.getUserId();
                }
                case IP -> {
                    if (ctx.getIp() == null || ctx.getIp().isBlank()) {
                        throw new IllegalArgumentException("IP is required");
                    }
                    yield ctx.getIp();
                }
                case API -> {
                    if (ctx.getPath() == null || ctx.getMethod() == null) {
                        throw new IllegalArgumentException("Path & Method required");
                    }
                    yield ctx.getPath() + ":" + ctx.getMethod();
                }
                case PRINCIPAL -> {
                    if (ctx.getPrincipal() == null || ctx.getPrincipal().isBlank()) {
                        throw new IllegalArgumentException("Principal required");
                    }
                    yield ctx.getPrincipal();
                }
            };

            return new RateLimitScope(rule.getName(), scopeId);
        } catch (RuntimeException ex) {
            metrics.recordError(
                rule.getName(),
                rule.getAlgorithm().name(),
                RateLimitErrorType.KEY_RESOLUTION_ERROR
            );
            throw ex;
        }
    }
}
