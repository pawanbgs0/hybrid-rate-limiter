package com.example.ratelimiter.core.impl.redis;

import com.example.ratelimiter.config.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.vocabulary.RateLimitErrorType;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.util.Collections;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

@RequiredArgsConstructor
@Slf4j
public class RedisTokenBucketRateLimiter implements RateLimiter {

    private final RuntimeRateLimiterConfig runtimeConfig;
    private final RedisTemplate<String, Object> redisTemplate;
    private final DefaultRedisScript<Long> script;
    private final RedisRateLimitKeyFactory redisRateLimitKeyFactory;
    private final RateLimiterMetrics metrics;

    @Override
    public boolean isAllowed(RateLimitScope scope) {

        RateLimiterConfigSnapshot config = runtimeConfig.snapshot();

        if (!config.enabled()) {
            return true;
        }

        log.debug("Using RedisTokenBucketRateLimiter");

        String redisKey = redisRateLimitKeyFactory.tokenKey(scope);
        long now = System.currentTimeMillis();
        long start = System.nanoTime();
        try {
            Long result = redisTemplate.execute(
                    Objects.requireNonNull(script),
                    Objects.requireNonNull(Collections.singletonList(redisKey)),
                    String.valueOf(now),
                    String.valueOf(config.refillRatePerMiliSecond()),
                    String.valueOf(config.capacity()));
            return result != null && result == 1L;

        } catch (Exception ex) {
            metrics.recordError(
                    scope.ruleName(),
                    RateLimiterAlgorithm.REDIS_TOKEN_BUCKET.name(),
                    RateLimitErrorType.REDIS_EXECUTION_ERROR);

            throw ex;

        } finally {

            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);

            metrics.recordRedisLatency(
                    RateLimiterAlgorithm.REDIS_TOKEN_BUCKET.name(),
                    durationMs);
        }
    }
}
