package com.example.ratelimiter.core.service;

import org.springframework.stereotype.Component;

import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.engine.RateLimiterEngine;
import com.example.ratelimiter.core.impl.NoOpRateLimiter;
import com.example.ratelimiter.core.key.impl.GlobalKeyResolver;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterRule;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Component
public class RateLimiterService {

    private final RateLimiter globalLimiter;
    private final NoOpRateLimiter globalNoOpLimiter;
    private final RateLimiterEngine ruleEngine;
    private final RuntimeRateLimiterConfig globalConfig;
    private final RuntimeRateLimiterRule ruleConfig;
    private final GlobalKeyResolver globalKeyResolver;

    public boolean allow(RateLimitContext ctx) {

        // Rate limiter is disabled globally
        if (!globalConfig.snapshot().enabled()) {
            return globalNoOpLimiter.isAllowed(null);
        }

        // global limiter only
        if (!ruleConfig.snapshot().enabled()) {
            String key = globalKeyResolver.resolve(ctx, null);
            return globalLimiter.isAllowed(key);
        }

        // rule-based limiter
        return ruleEngine.allow(ctx);
    }
}
