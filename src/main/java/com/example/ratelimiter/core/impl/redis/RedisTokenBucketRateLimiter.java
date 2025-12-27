package com.example.ratelimiter.core.impl.redis;

import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.util.Collections;
import java.util.Objects;

@RequiredArgsConstructor
@Slf4j
public class RedisTokenBucketRateLimiter implements RateLimiter {

    private final RuntimeRateLimiterConfig runtimeConfig;
    private final RedisTemplate<String, Object> redisTemplate;
    private final DefaultRedisScript<Long> script;
    private final RedisRateLimitKeyFactory redisRateLimitKeyFactory;

    @Override
    public boolean isAllowed(RateLimitScope scope) {

        RateLimiterConfigSnapshot config = runtimeConfig.snapshot();

        if (!config.enabled()) {
            return true;
        }

        log.info("Using RedisTokenBucketRateLimiter");

        String redisKey = redisRateLimitKeyFactory.tokenKey(scope);
        long now = System.currentTimeMillis();

        Long result = redisTemplate.execute(
                Objects.requireNonNull(script),
                Objects.requireNonNull(Collections.singletonList(redisKey)),
                String.valueOf(now),
                String.valueOf(config.refillRatePerMiliSecond()),
                String.valueOf(config.capacity())
        );

        return result != null && result == 1L;
    }
}
