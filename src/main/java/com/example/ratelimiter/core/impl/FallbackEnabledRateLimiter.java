package com.example.ratelimiter.core.impl;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.autoconfigure.constants.RuleName;
import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@RequiredArgsConstructor
@Slf4j
public class FallbackEnabledRateLimiter implements RateLimiter {

    private final RateLimiter primaryLimiter;
    private final RateLimiter fallbackLimiter;
    private final boolean failOpen;

    @Override
    public RateLimitDecision isAllowed(RateLimitScope scope) {
        try {
            RateLimitDecision primaryDecision = primaryLimiter.isAllowed(scope);
            if (primaryDecision == null) {
                log.warn("Primary limiter returned null for scope={}. Defaulting to ALLOWED.", scope);
                return RateLimitDecision.allow(scope.ruleName(), RateLimiterAlgorithm.NO_OP,
                        0, 0, 0);
            }
            return primaryDecision;
        } catch (Exception primaryEx) {
            log.error("Primary rate limiter failed for scope={}: {}", scope, primaryEx.getMessage(), primaryEx);

            RateLimitDecision fallbackDecision;
            try {
                fallbackDecision = fallbackLimiter.isAllowed(scope);
                if (fallbackDecision == null) {
                    log.warn("Fallback limiter returned null for scope={}. Defaulting to ALLOWED.", scope);
                    fallbackDecision = RateLimitDecision.allow(scope.ruleName(), RateLimiterAlgorithm.NO_OP,
                            0, 0, 0);
                }
            } catch (Exception fallbackEx) {
                log.error("Fallback rate limiter also failed for scope={}: {}", scope, fallbackEx.getMessage(), fallbackEx);

                // Fail-safe decision
                return failOpen
                        ? RateLimitDecision.allow(scope.ruleName(), RateLimiterAlgorithm.NO_OP,
                        0, 0, 0)
                        : RateLimitDecision.block(RuleName.FAILSAFE.name(), RateLimiterAlgorithm.NO_OP,
                        0, 0, 0);
            }

            if (failOpen) {
                return fallbackDecision;
            } else {
                return RateLimitDecision.block(
                        fallbackDecision.ruleName(),
                        fallbackDecision.algorithm(),
                        fallbackDecision.limit(),
                        fallbackDecision.remaining(),
                        fallbackDecision.resetEpochSeconds()
                );
            }
        }
    }
}
