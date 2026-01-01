package com.example.ratelimiter.core;

import com.example.ratelimiter.core.key.RateLimitScope;

public interface RateLimiter {
    RateLimitDecision isAllowed(RateLimitScope scope);
}