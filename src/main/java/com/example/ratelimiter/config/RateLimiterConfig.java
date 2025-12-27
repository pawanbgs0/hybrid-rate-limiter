package com.example.ratelimiter.config;

import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.impl.DynamicRateLimiter;
import com.example.ratelimiter.core.impl.InMemoryFixedWindowRateLimiter;
import com.example.ratelimiter.core.impl.InMemoryTokenBucketRateLimiter;
import com.example.ratelimiter.core.impl.NoOpRateLimiter;
import com.example.ratelimiter.core.impl.redis.RedisRateLimitKeyFactory;
import com.example.ratelimiter.core.impl.redis.RedisTokenBucketRateLimiter;
import com.example.ratelimiter.core.registry.RateLimiterRegistry;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

@Slf4j
@Configuration
@EnableConfigurationProperties(RateLimiterProperties.class)
@RequiredArgsConstructor
public class RateLimiterConfig {

    private final RateLimiterProperties properties;

    @Bean
    public NoOpRateLimiter noOpRateLimiter() {
        return new NoOpRateLimiter();
    }

    @Bean
    public RuntimeRateLimiterConfig runtimeRateLimiterConfig() {

        RateLimiterConfigSnapshot initialSnapshot = new RateLimiterConfigSnapshot(
                properties.getCapacity(),
                properties.getRefillRatePerSecond() / 1000.0, // Convert to per millisecond
                properties.getWindowSeconds(),
                properties.getMaxRequests(),
                properties.getAlgorithm(),
                properties.isEnabled());

        return new RuntimeRateLimiterConfig(initialSnapshot);
    }

    @Bean
    public InMemoryFixedWindowRateLimiter fixedWindowRateLimiter(RuntimeRateLimiterConfig runtimeConfig) {
        return new InMemoryFixedWindowRateLimiter(runtimeConfig);
    }

    @Bean
    public InMemoryTokenBucketRateLimiter tokenBucketRateLimiter(RuntimeRateLimiterConfig runtimeConfig) {
        return new InMemoryTokenBucketRateLimiter(runtimeConfig);
    }

    @Bean
    public RedisTokenBucketRateLimiter redisTokenBucketRateLimiter(
            RuntimeRateLimiterConfig runtimeConfig,
            RedisTemplate<String, Object> redisTemplate,
            DefaultRedisScript<Long> tokenBucketScript,
            RedisRateLimitKeyFactory redisRateLimitKeyFactory) {
        return new RedisTokenBucketRateLimiter(runtimeConfig, redisTemplate, tokenBucketScript, redisRateLimitKeyFactory);
    }

    @Bean
    @Primary
    public RateLimiter rateLimiter(
            RuntimeRateLimiterConfig runtimeConfig,
            InMemoryFixedWindowRateLimiter fixedWindow,
            InMemoryTokenBucketRateLimiter tokenBucket,
            RedisTokenBucketRateLimiter redisTokenBucket) {
        return new DynamicRateLimiter(runtimeConfig, fixedWindow, tokenBucket, redisTokenBucket);
    }

    @Bean
    public RateLimiterRegistry rateLimiterRegistry(
            InMemoryFixedWindowRateLimiter fixedWindow,
            InMemoryTokenBucketRateLimiter tokenBucket,
            RedisTokenBucketRateLimiter redisTokenBucket
    ) {
        return new RateLimiterRegistry(fixedWindow, tokenBucket, redisTokenBucket);
    }
}