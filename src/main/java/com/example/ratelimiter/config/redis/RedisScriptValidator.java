package com.example.ratelimiter.config.redis;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import com.example.ratelimiter.config.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.config.constants.RuleName;
import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.vocabulary.RateLimitErrorType;

import jakarta.annotation.PostConstruct;

@Configuration
public class RedisScriptValidator {

    private final RateLimiterMetrics metrics;
    private final DefaultRedisScript<Long> tokenBucketLuaScript;

    public RedisScriptValidator(RateLimiterMetrics metrics, DefaultRedisScript<Long> tokenBucketLuaScript) {
        this.metrics = metrics;
        this.tokenBucketLuaScript = tokenBucketLuaScript;
    }

    @PostConstruct
    public void validate() {
        try {
            if (tokenBucketLuaScript == null) {
                metrics.recordError(RuleName.GLOBAL.name(), RateLimiterAlgorithm.REDIS_TOKEN_BUCKET_STRING, RateLimitErrorType.SCRIPT_LOAD_ERROR);
                throw new IllegalStateException("Redis Lua script not loaded");
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}

