package com.example.ratelimiter.core.key;

import com.example.ratelimiter.config.rule.RateLimiterRuleConfig;
import com.example.ratelimiter.core.RateLimitContext;

public interface RateLimitKeyResolver {
    String resolve(RateLimitContext context, RateLimiterRuleConfig rules);
}
