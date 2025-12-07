package com.example.ratelimiter.core;

public interface RateLimiter {
    boolean isAllowed(String key);  // Check if request allowed for key (e.g., IP)
}