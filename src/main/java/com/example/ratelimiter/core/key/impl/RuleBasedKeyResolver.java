package com.example.ratelimiter.core.key.impl;

import org.springframework.stereotype.Component;

import com.example.ratelimiter.config.rule.RateLimiterRuleConfig;
import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.key.RateLimitKeyResolver;

import java.util.Objects;

@Component
public class RuleBasedKeyResolver implements RateLimitKeyResolver {

    @Override
    public String resolve(RateLimitContext ctx, RateLimiterRuleConfig rule) {
        Objects.requireNonNull(ctx, "RateLimitContext must not be null");
        Objects.requireNonNull(rule, "RateLimiterRuleConfig must not be null");
        Objects.requireNonNull(rule.getType(), "Rule type must not be null");
        Objects.requireNonNull(rule.getName(), "Rule name must not be null");

        String identifier = switch (rule.getType()) {
            case USER -> {
                if (ctx.getUserId() == null || ctx.getUserId().isBlank()) {
                    throw new IllegalArgumentException("User ID is required for USER rule");
                }
                yield ctx.getUserId();
            }
            case IP -> {
                if (ctx.getIp() == null || ctx.getIp().isBlank()) {
                    throw new IllegalArgumentException("IP is required for IP rule");
                }
                yield ctx.getIp();
            }
            case API -> {
                if (ctx.getPath() == null || ctx.getMethod() == null) {
                    throw new IllegalArgumentException("Path and Method are required for API rule");
                }
                yield ctx.getPath() + ":" + ctx.getMethod();
            }
            case PRINCIPAL -> {
                if (ctx.getPrincipal() == null || ctx.getPrincipal().isBlank()) {
                    throw new IllegalArgumentException("Principal is required for PRINCIPAL rule");
                }
                yield ctx.getPrincipal();
            }
        };

        // 🔑 FINAL, STABLE KEY FORMAT
        return rule.getType().name() + ":" + identifier + ":" + rule.getName();
    }
}
