package com.example.ratelimiter.core.service;

import org.springframework.stereotype.Component;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.autoconfigure.constants.RuleName;
import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.engine.RateLimiterEngine;
import com.example.ratelimiter.core.impl.NoOpRateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterRule;
import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.vocabulary.RateLimitStatus;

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

    public RateLimitDecision allow(RateLimitContext ctx) {

        // Rate limiter is disabled globally → use NO_OP
        if (!globalConfig.snapshot().enabled()) {

            log.debug("Global rate limiting is disabled. Allowing all requests.");
            RateLimitDecision decision = globalNoOpLimiter.isAllowed(null);

            metrics.recordDecision(
                    RuleName.GLOBAL.name(),
                    RateLimiterAlgorithm.NO_OP_STRING,
                    RateLimitStatus.ALLOWED
            );

            return decision;
        }

        // Global limiter only
        if (!ruleConfig.snapshot().enabled()) {

            RateLimitScope globalScope = RateLimitScope.global(ctx.getIp());
            String algorithm = globalConfig.snapshot().algorithm().name();

            log.debug("Applying global rate limiter with scope: {} and algorithm: {}", globalScope, algorithm);

            RateLimitDecision decision = globalLimiter.isAllowed(globalScope);

            metrics.recordDecision(
                    RuleName.GLOBAL.name(),
                    algorithm,
                    decision.allowed() ? RateLimitStatus.ALLOWED : RateLimitStatus.BLOCKED
            );

            return decision;
        }

        // Rule-based limiter
        RateLimitDecision decision = ruleEngine.allow(ctx);

        metrics.recordDecision(
                decision.ruleName(),
                decision.algorithm().name(),
                decision.allowed() ? RateLimitStatus.ALLOWED : RateLimitStatus.BLOCKED
        );

        return decision;
    }
}
