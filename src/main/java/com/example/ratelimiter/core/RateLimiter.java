package com.example.ratelimiter.core;

public interface RateLimiter {
    boolean isAllowed(String key);
}