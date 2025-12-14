package com.example.ratelimiter.core.impl;

import com.example.ratelimiter.config.RateLimiterAlgorithm;
import com.example.ratelimiter.config.RateLimiterConfig;
import com.example.ratelimiter.config.RateLimiterConfigConstants;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.impl.redis.RedisTokenBucketRateLimiter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
    classes = RateLimiterConfig.class,
    properties = RateLimiterConfigConstants.ALGO_CONFIG_KEY_NAME + "=" + RateLimiterAlgorithm.REDIS_TOKEN_BUCKET_STRING
)
class AlgorithmSwitchTest {

    @Autowired
    RateLimiter rateLimiter;

    // Mock Redis beans so context can load without real Redis
    @MockBean
    RedisTemplate<String, Object> redisTemplate;

    @MockBean
    DefaultRedisScript<Long> tokenBucketScript;

    @Test
    void redisAlgorithmIsSelected() {
        assertTrue(rateLimiter instanceof RedisTokenBucketRateLimiter,
            "RateLimiter bean should be an instance of RedisTokenBucketRateLimiter."
        );
    }
}
