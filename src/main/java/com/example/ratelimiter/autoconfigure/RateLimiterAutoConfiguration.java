package com.example.ratelimiter.autoconfigure;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterConfigConstants;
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
import com.example.ratelimiter.metrics.RateLimiterMetrics;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

@Slf4j
@AutoConfiguration
@EnableConfigurationProperties(RateLimiterProperties.class)
@RequiredArgsConstructor
@ConditionalOnProperty(
    prefix = RateLimiterConfigConstants.CONFIGURATION_KEY_PREFIX,
    name = "enabled",
    havingValue = "true",
    matchIfMissing = true
)
public class RateLimiterAutoConfiguration {

    private final RateLimiterProperties properties;

    @Bean
    @ConditionalOnMissingBean(NoOpRateLimiter.class)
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
                properties.isEnabled(),
                properties.isFailOpen());

        return new RuntimeRateLimiterConfig(initialSnapshot);
    }

    @Bean
    public InMemoryFixedWindowRateLimiter fixedWindowRateLimiter(RuntimeRateLimiterConfig runtimeConfig, RateLimiterMetrics metrics) {
        return new InMemoryFixedWindowRateLimiter(runtimeConfig, metrics);
    }

    @Bean
    public InMemoryTokenBucketRateLimiter tokenBucketRateLimiter(RuntimeRateLimiterConfig runtimeConfig, RateLimiterMetrics metrics) {
        return new InMemoryTokenBucketRateLimiter(runtimeConfig, metrics);
    }

    @Bean
    public RedisTokenBucketRateLimiter redisTokenBucketRateLimiter(
            RuntimeRateLimiterConfig runtimeConfig,
            RedisTemplate<String, Object> redisTemplate,
            RedisScript<List<Long>> tokenBucketScript,
            RedisRateLimitKeyFactory redisRateLimitKeyFactory,
            RateLimiterMetrics metrics) {
        return new RedisTokenBucketRateLimiter(runtimeConfig, redisTemplate, tokenBucketScript, redisRateLimitKeyFactory, metrics);
    }

    @Bean
    @Primary
    @ConditionalOnMissingBean(name = "rateLimiter")
    public RateLimiter rateLimiter(
            RuntimeRateLimiterConfig runtimeConfig,
            InMemoryFixedWindowRateLimiter fixedWindow,
            InMemoryTokenBucketRateLimiter tokenBucket,
            RedisTokenBucketRateLimiter redisTokenBucket,
            RateLimiterMetrics metrics) {
        return new DynamicRateLimiter(runtimeConfig, fixedWindow, tokenBucket, redisTokenBucket, metrics);
    }

    @Bean
    public RateLimiterRegistry rateLimiterRegistry(
            InMemoryFixedWindowRateLimiter fixedWindow,
            InMemoryTokenBucketRateLimiter tokenBucket,
            RedisTokenBucketRateLimiter redisTokenBucket,
            NoOpRateLimiter NoOp,
            RateLimiterMetrics metrics
    ) {
        return new RateLimiterRegistry(fixedWindow, tokenBucket, redisTokenBucket, NoOp, metrics);
    }
}