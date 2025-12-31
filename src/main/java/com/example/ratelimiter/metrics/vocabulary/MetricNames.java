package com.example.ratelimiter.metrics.vocabulary;

public final class MetricNames {

    private MetricNames() {}

    public static final String DECISIONS = "rate_limiter.decisions";
    public static final String REDIS_LATENCY = "rate_limiter.redis.latency";
    public static final String IN_MEMORY_LATENCY = "rate_limiter.in_memory.latency";
    public static final String ERRORS = "rate_limiter.errors";
}

