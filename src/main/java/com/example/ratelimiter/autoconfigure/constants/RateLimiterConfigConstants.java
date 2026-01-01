package com.example.ratelimiter.autoconfigure.constants;

public final class RateLimiterConfigConstants {
    public static final String CONFIGURATION_KEY_PREFIX = "rate.limiter";
    public static final String CONFIGURATION_RULES_KEY_PREFIX = "rate.rule-based-limiter";
    public static final String ALGO_CONFIG_KEY_NAME = "rate.limiter.algorithm";
    public static final String REDIS_TOKEN_BUCKET_LUA_SCRIPT_PATH = "scripts/redis_token_bucket.lua";

    // Redis
    public static final String REDIS_IMAGE_NAME = "redis";
    public static final int REDIS_VERSION = 7;
    public static final int REDIS_DEFAULT_PORT = 6379;
    public static final int REDIS_KEY_EXPIRATION_MS = 3600000;
}
