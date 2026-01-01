package com.example.ratelimiter.core.key;

import com.example.ratelimiter.autoconfigure.rule.RateLimiterRuleConfig;
import com.example.ratelimiter.core.RateLimitContext;

public interface RateLimitKeyResolver {
    RateLimitScope resolve(RateLimitContext context, RateLimiterRuleConfig rules);
}
