package com.example.ratelimiter.autoconfigure.redis;

import java.util.List;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.script.RedisScript;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.autoconfigure.constants.RuleName;
import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.vocabulary.RateLimitErrorType;

import jakarta.annotation.PostConstruct;

@Configuration
public class RedisScriptValidator {

    private final RateLimiterMetrics metrics;
    private final RedisScript<List<Long>> tokenBucketLuaScript;

    public RedisScriptValidator(RateLimiterMetrics metrics, RedisScript<List<Long>> tokenBucketLuaScript) {
        this.metrics = metrics;
        this.tokenBucketLuaScript = tokenBucketLuaScript;
    }

    @PostConstruct
    public void validate() {
        if (tokenBucketLuaScript == null) {
            metrics.recordError(
                RuleName.GLOBAL.name(),
                RateLimiterAlgorithm.REDIS_TOKEN_BUCKET_STRING,
                RateLimitErrorType.SCRIPT_LOAD_ERROR
            );
            throw new IllegalStateException("Redis Lua script not loaded");
        }
    }
}
