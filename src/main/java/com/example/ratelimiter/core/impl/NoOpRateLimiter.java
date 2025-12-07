package com.example.ratelimiter.core.impl;

import com.example.ratelimiter.core.RateLimiter;

public class NoOpRateLimiter implements RateLimiter {
    @Override
    public boolean isAllowed(String key) {
        return true; // always allow
    }
}
