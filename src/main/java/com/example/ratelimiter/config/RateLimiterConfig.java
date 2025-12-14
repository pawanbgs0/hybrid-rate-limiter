package com.example.ratelimiter.config;

import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.impl.InMemoryFixedWindowRateLimiter;
import com.example.ratelimiter.core.impl.InMemoryTokenBucketRateLimiter;
import com.example.ratelimiter.core.impl.NoOpRateLimiter;
import com.example.ratelimiter.core.impl.redis.RedisTokenBucketRateLimiter;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.ObjectProvider;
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

    private final ObjectProvider<RedisTemplate<String, Object>> redisTemplateProvider;
    private final ObjectProvider<DefaultRedisScript<Long>> tokenBucketScriptProvider;

    @PostConstruct
    void logStartupConfig() {
        log.info("RateLimiter enabled: {}", properties.isEnabled());
        log.info("RateLimiter algorithm: {}", properties.getAlgorithm());
    }

    @Bean
    @Primary
    public RateLimiter rateLimiter() {

        if (!properties.isEnabled()) {
            log.warn("RateLimiter disabled — using NoOpRateLimiter");
            return new NoOpRateLimiter();
        }

        return switch (properties.getAlgorithm()) {

            case IN_MEMORY_FIXED_WINDOW -> {
                log.info("Using In-Memory Fixed Window Rate Limiter");
                yield new InMemoryFixedWindowRateLimiter(
                        properties.getWindowSeconds(),
                        properties.getMaxRequests()
                );
            }

            case IN_MEMORY_TOKEN_BUCKET -> {
                log.info("Using In-Memory Token Bucket Rate Limiter");
                yield new InMemoryTokenBucketRateLimiter(
                        properties.getCapacity(),
                        properties.getRefillRatePerMiliSecond()
                );
            }

            case REDIS_TOKEN_BUCKET -> {
                log.info("Using Redis Token Bucket Rate Limiter");

                RedisTemplate<String, Object> redisTemplate =
                        redisTemplateProvider.getIfAvailable();
                DefaultRedisScript<Long> script =
                        tokenBucketScriptProvider.getIfAvailable();

                if (redisTemplate == null || script == null) {
                    throw new IllegalStateException(
                        "REDIS_TOKEN_BUCKET selected but Redis is not configured"
                    );
                }

                yield new RedisTokenBucketRateLimiter(
                        redisTemplate,
                        script,
                        properties.getCapacity(),
                        properties.getRefillRatePerMiliSecond()
                );
            }
        };
    }
}
