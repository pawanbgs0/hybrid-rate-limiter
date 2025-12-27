package com.example.ratelimiter.core.impl;

import com.example.ratelimiter.config.RateLimiterConfig;
import com.example.ratelimiter.config.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.config.constants.RateLimiterConfigConstants;
import com.example.ratelimiter.core.impl.redis.RedisTokenBucketRateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(classes = RateLimiterConfig.class, properties = RateLimiterConfigConstants.ALGO_CONFIG_KEY_NAME + "="
        + RateLimiterAlgorithm.REDIS_TOKEN_BUCKET_STRING)
class AlgorithmSwitchTest {

    @MockBean
    InMemoryFixedWindowRateLimiter fixedWindow;

    @MockBean
    InMemoryTokenBucketRateLimiter tokenBucket;

    @MockBean
    RedisTokenBucketRateLimiter redisTokenBucket;

    @Autowired
    DynamicRateLimiter rateLimiter;

    @Test
    void delegatesToCorrectLimiter() {
        RateLimitScope scope = new RateLimitScope("test-rule", "test-key");
        when(redisTokenBucket.isAllowed(scope)).thenReturn(true);

        assertTrue(rateLimiter.isAllowed(scope));

        verify(redisTokenBucket, times(1)).isAllowed(scope);
        verify(fixedWindow, never()).isAllowed(any());
        verify(tokenBucket, never()).isAllowed(any());
    }
}
