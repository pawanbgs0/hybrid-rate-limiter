package com.example.ratelimiter.core.impl.redis;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.autoconfigure.constants.RateLimiterConfigConstants;
import com.example.ratelimiter.autoconfigure.constants.RateLimiterRuleName;
import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.vocabulary.RateLimitErrorType;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

@RequiredArgsConstructor
@Slf4j
public class RedisTokenBucketRateLimiter implements RateLimiter {

    private final RuntimeRateLimiterConfig runtimeConfig;
    private final RedisTemplate<String, Object> redisTemplate;
    private final RedisScript<List<Long>> script;  // Fully parameterized, no raw types

    private final RedisRateLimitKeyFactory redisRateLimitKeyFactory;
    private final RateLimiterMetrics metrics;

    @Override
    public RateLimitDecision isAllowed(RateLimitScope scope) {

        RateLimiterConfigSnapshot config = runtimeConfig.snapshot();

        if (!config.enabled()) {
            long nowSec = System.currentTimeMillis() / 1000;
            return RateLimitDecision.allow(
                    RateLimiterRuleName.NO_OP_STRING,
                    RateLimiterAlgorithm.NO_OP,
                    config.capacity(),
                    config.capacity(),
                    nowSec + 60);
        }

        log.debug("Using RedisTokenBucketRateLimiter");

        String redisKey = redisRateLimitKeyFactory.tokenKey(scope);
        long nowMs = System.currentTimeMillis();
        long start = System.nanoTime();

        try {
            List<Long> result = (List<Long>) redisTemplate.execute(
                    Objects.requireNonNull(script),
                    Objects.requireNonNull(Collections.singletonList(redisKey)),
                    String.valueOf(nowMs),
                    String.valueOf(config.refillRatePerMiliSecond()),
                    String.valueOf(config.capacity()),
                    String.valueOf(RateLimiterConfigConstants.REDIS_KEY_EXPIRATION_MS));

            if (result == null || result.size() != 3) {
                throw new IllegalStateException("Invalid Redis token bucket script result: " + result);
            }

            boolean allowed = result.get(0) == 1L;
            long remaining = result.get(1);
            long resetEpochSeconds = result.get(2) / 1000;

            if (allowed) {
                return RateLimitDecision.allow(
                        scope.ruleName(),
                        RateLimiterAlgorithm.REDIS_TOKEN_BUCKET,
                        config.capacity(),
                        remaining,
                        resetEpochSeconds);
            } else {
                return RateLimitDecision.block(
                        scope.ruleName(),
                        RateLimiterAlgorithm.REDIS_TOKEN_BUCKET,
                        config.capacity(),
                        remaining,
                        resetEpochSeconds);
            }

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