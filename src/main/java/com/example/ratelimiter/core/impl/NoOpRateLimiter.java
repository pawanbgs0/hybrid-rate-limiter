package com.example.ratelimiter.core.impl;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.autoconfigure.constants.RateLimiterRuleName;
import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;

public class NoOpRateLimiter implements RateLimiter {
    @Override
    public RateLimitDecision isAllowed(RateLimitScope scope) {
        return RateLimitDecision.allow(RateLimiterRuleName.NO_OP_STRING, RateLimiterAlgorithm.NO_OP, 0, 0,
                System.currentTimeMillis() / 1000); // always allow
    }
}
