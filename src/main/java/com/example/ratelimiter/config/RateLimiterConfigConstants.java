package com.example.ratelimiter.config;

public final class RateLimiterConfigConstants {
    public static final String CONFIGURATION_KEY_PREFIX = "rate.limiter";
    public static final String ALGO_CONFIG_KEY_NAME = "rate.limiter.algorithm";
    public static final String REDIS_TOKEN_BUCKET_LUA_SCRIPT_PATH = "scripts/redis_token_bucket.lua";
}
