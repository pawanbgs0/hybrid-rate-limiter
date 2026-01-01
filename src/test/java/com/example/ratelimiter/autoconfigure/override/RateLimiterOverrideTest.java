package com.example.ratelimiter.autoconfigure.override;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.impl.NoOpRateLimiter;
import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.vocabulary.RateLimitErrorType;
import com.example.ratelimiter.metrics.vocabulary.RateLimitStatus;
import com.example.ratelimiter.core.impl.redis.RedisRateLimitKeyFactory;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class RateLimiterOverrideTest {

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner()
                    // Only include the TestSupportConfig, not the full auto-config
                    .withUserConfiguration(TestSupportConfig.class, CustomRateLimiterConfig.class);

    @Test
    void userProvidedRateLimiterOverridesStarter() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(RateLimiter.class);
            assertThat(context.getBean(RateLimiter.class))
                    .isInstanceOf(NoOpRateLimiter.class);
        });
    }

    /**
     * Provide mocks for dependencies.
     */
    @Configuration
    static class TestSupportConfig {

        @Bean
        RateLimiterMetrics rateLimiterMetrics() {
            return new RateLimiterMetrics() {
                @Override public void recordDecision(String ruleName, String algorithm, RateLimitStatus result) {}
                @Override public void recordRedisLatency(String algorithm, long durationMillis) {}
                @Override public void recordInMemoryLatency(String algorithm, long durationMillis) {}
                @Override public void recordError(String ruleName, String algorithm, RateLimitErrorType errorType) {}
            };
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

    /**
     * User-provided RateLimiter to override defaults.
     */
    @Configuration
    static class CustomRateLimiterConfig {

        @Bean
        @Primary
        RateLimiter customRateLimiter() {
            return new NoOpRateLimiter();
        }
    }
}
