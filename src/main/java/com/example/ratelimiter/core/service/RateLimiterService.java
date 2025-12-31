package com.example.ratelimiter.core.service;

import org.springframework.stereotype.Component;

import com.example.ratelimiter.config.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.config.constants.RuleName;
import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.engine.RateLimiterEngine;
import com.example.ratelimiter.core.impl.NoOpRateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterRule;
import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.vocabulary.RateLimitResult;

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
    private final RateLimiterMetrics metrics;

    public boolean allow(RateLimitContext ctx) {

        // Rate limiter is disabled globally
        if (!globalConfig.snapshot().enabled()) {

            log.debug("Global rate limiting is disabled. Allowing all requests.");
            boolean allowed = globalNoOpLimiter.isAllowed(null);

            metrics.recordDecision(
                RuleName.GLOBAL.name(),
                RateLimiterAlgorithm.NO_OP_STRING,
                RateLimitResult.ALLOWED
            );

            return allowed;
        }

        // global limiter only
        if (!ruleConfig.snapshot().enabled()) {

            RateLimitScope globalScope = RateLimitScope.global(ctx.getIp());
            String algorithm = globalConfig.snapshot().algorithm().name();

            log.debug("Applying global rate limiter with scope: {} and algorithm: {}", globalScope, algorithm);

            boolean allowed = globalLimiter.isAllowed(globalScope);

            metrics.recordDecision(
                RuleName.GLOBAL.name(),
                algorithm,
                allowed ? RateLimitResult.ALLOWED : RateLimitResult.BLOCKED
            );

            return allowed;
        }

        // rule-based limiter
        RateLimitDecision decision = ruleEngine.allow(ctx);
        metrics.recordDecision(
            decision.ruleName(),
            decision.algorithm().name(),
            decision.allowed() ? RateLimitResult.ALLOWED : RateLimitResult.BLOCKED
        );

        return decision.allowed();
    }
}
