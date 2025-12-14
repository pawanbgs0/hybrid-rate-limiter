package com.example.ratelimiter.core.impl.redis;

import com.example.ratelimiter.core.RateLimiter;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.util.Collections;
import java.util.Objects;

public class RedisTokenBucketRateLimiter implements RateLimiter {

    private final RedisTemplate<String, Object> redisTemplate;
    private final DefaultRedisScript<Long> script;
    private final int capacity;
    private final double refillRate; // tokens per millisecond

    public RedisTokenBucketRateLimiter(
            RedisTemplate<String, Object> redisTemplate,
            DefaultRedisScript<Long> script,
            int capacity,
            double refillRate) {
        this.redisTemplate = redisTemplate;
        this.script = script;
        this.capacity = capacity;
        this.refillRate = refillRate;
    }

    @Override
    public boolean isAllowed(String key) {
        String redisKey = "ratelimit:" + key;

        Long result = redisTemplate.execute(
                Objects.requireNonNull(script),
                Objects.requireNonNull(Collections.singletonList(redisKey)),
                String.valueOf(System.currentTimeMillis()),
                String.valueOf(refillRate),
                String.valueOf(capacity));

        return result != null && result == 1L;
    }
}
