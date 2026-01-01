package com.example.ratelimiter.autoconfigure.override;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import com.example.ratelimiter.autoconfigure.RateLimiterAutoConfiguration;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.core.impl.redis.RedisRateLimitKeyFactory;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class FailOpenConfigurationTest {

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner()
                    .withConfiguration(AutoConfigurations.of(RateLimiterAutoConfiguration.class))
                    .withUserConfiguration(MockedBeansConfig.class);

    @Test
    void failOpenEnabledIsPropagated() {
        contextRunner
                .withPropertyValues(
                        "rate.limiter.enabled=true",
                        "rate.limiter.fail-open=true"
                )
                .run(context -> {
                    RuntimeRateLimiterConfig config =
                            context.getBean(RuntimeRateLimiterConfig.class);

                    assertThat(config.snapshot().failOpen()).isTrue();
                });
    }

    /**
     * Provide mocks for all dependencies required by auto-configuration
     */
    @Configuration(proxyBeanMethods = false)
    static class MockedBeansConfig {

        @Bean
        RateLimiterMetrics rateLimiterMetrics() {
            return mock(RateLimiterMetrics.class);
        }

        @Bean
        @SuppressWarnings("unchecked")
        RedisTemplate<String, Object> redisTemplate() {
            return mock(RedisTemplate.class);
        }

        @Bean
        @SuppressWarnings("unchecked")
        RedisScript<List<Long>> redisScript() {
            return mock(RedisScript.class);
        }

        @Bean
        RedisRateLimitKeyFactory redisRateLimitKeyFactory() {
            return mock(RedisRateLimitKeyFactory.class);
        }
    }
}
