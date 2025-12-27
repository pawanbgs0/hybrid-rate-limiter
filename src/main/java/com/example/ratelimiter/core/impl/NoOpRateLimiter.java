package com.example.ratelimiter.core.impl;

import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;

public class NoOpRateLimiter implements RateLimiter {
    @Override
    public boolean isAllowed(RateLimitScope scope) {
        return true; // always allow
    }
}
