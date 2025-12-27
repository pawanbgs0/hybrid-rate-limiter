package com.example.ratelimiter.core.service;

import org.springframework.stereotype.Component;

import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.engine.RateLimiterEngine;
import com.example.ratelimiter.core.impl.NoOpRateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.key.impl.GlobalKeyResolver;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterRule;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RequiredArgsConstructor
@Component
@Slf4j
public class RateLimiterService {

    private final RateLimiter globalLimiter;
    private final NoOpRateLimiter globalNoOpLimiter;
    private final RateLimiterEngine ruleEngine;
    private final RuntimeRateLimiterConfig globalConfig;
    private final RuntimeRateLimiterRule ruleConfig;

    public boolean allow(RateLimitContext ctx) {

        // Rate limiter is disabled globally
        if (!globalConfig.snapshot().enabled()) {
            log.info("Global rate limiting is disabled. Allowing all requests.");
            return globalNoOpLimiter.isAllowed(null);
        }

        // global limiter only
        if (!ruleConfig.snapshot().enabled()) {
            RateLimitScope globalScope = RateLimitScope.global(ctx.getIp());
            log.debug("Applying global rate limiter with scope: {}", globalScope);
            return globalLimiter.isAllowed(globalScope);
        }

        // rule-based limiter
        return ruleEngine.allow(ctx);
    }
}
