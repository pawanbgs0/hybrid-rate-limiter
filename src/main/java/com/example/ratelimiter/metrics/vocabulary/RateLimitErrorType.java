package com.example.ratelimiter.metrics.vocabulary;

public enum RateLimitErrorType {
    REDIS_EXECUTION_ERROR,
    KEY_RESOLUTION_ERROR,
    SCRIPT_LOAD_ERROR,
    UNKNOWN_ALGORITHM
}
