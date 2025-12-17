package com.example.ratelimiter.core.key.impl;

import org.springframework.stereotype.Component;

import com.example.ratelimiter.config.rule.RateLimiterRuleConfig;
import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.key.RateLimitKeyResolver;

@Component
public class RuleBasedKeyResolver implements RateLimitKeyResolver {

    @Override
    public String resolve(RateLimitContext ctx, RateLimiterRuleConfig rule) {

        return switch (rule.getType()) {
            case USER -> "user:" + ctx.getUserId();
            case IP -> "ip:" + ctx.getIp();
            case API -> "api:" + ctx.getPath() + ":" + ctx.getMethod();
            case PRINCIPAL -> "principal:" + ctx.getPrincipal();
        };
    }
}
