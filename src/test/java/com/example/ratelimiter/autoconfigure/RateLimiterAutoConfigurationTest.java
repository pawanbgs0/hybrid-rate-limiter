package com.example.ratelimiter.autoconfigure;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.impl.DynamicRateLimiter;
import com.example.ratelimiter.core.impl.redis.RedisRateLimitKeyFactory;
import com.example.ratelimiter.metrics.RateLimiterMetrics;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class RateLimiterAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(RateLimiterAutoConfiguration.class))
            .withUserConfiguration(MockedBeansConfig.class); // add mocks

    @Test
    void rateLimiterBeanIsCreatedWhenEnabled() {
        contextRunner
                .withPropertyValues("rate.limiter.enabled=true")
                .run(context -> {
                    RateLimiter rateLimiter = context.getBean(RateLimiter.class);
                    assertThat(rateLimiter).isInstanceOf(DynamicRateLimiter.class);
                });
    }

    @Test
    void rateLimiterBeanIsNotCreatedWhenDisabled() {
        contextRunner
                .withPropertyValues("rate.limiter.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(RateLimiter.class));
    }

    @Configuration(proxyBeanMethods = false)
    static class MockedBeansConfig {

        @Bean
        public RateLimiterMetrics rateLimiterMetrics() {
            return mock(RateLimiterMetrics.class);
        }

        @Bean
        @SuppressWarnings("unchecked")
        public RedisTemplate<String, Object> redisTemplate() {
            return mock(RedisTemplate.class);
        }

        @Bean
        @SuppressWarnings("unchecked")
        public RedisScript<List<Long>> tokenBucketScript() {
            return mock(RedisScript.class);
        }

        @Bean
        public RedisRateLimitKeyFactory redisRateLimitKeyFactory() {
            return mock(RedisRateLimitKeyFactory.class);
        }
    }
}
