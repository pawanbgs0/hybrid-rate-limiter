package com.example.ratelimiter.core.key.impl;

import org.springframework.stereotype.Component;

import com.example.ratelimiter.config.rule.RateLimiterRuleConfig;
import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.key.RateLimitKeyResolver;

@Component
public class GlobalKeyResolver implements RateLimitKeyResolver {

    @Override
    public String resolve(RateLimitContext context, RateLimiterRuleConfig rule) {
        // user_id, principal, api path etc. are ignored for global key
        return "global:" + context.getIp();
    }
}
