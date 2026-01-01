package com.example.ratelimiter.autoconfigure.redis;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class RedisRateLimiterAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner()
                    .withConfiguration(AutoConfigurations.of(RedisRateLimiterAutoConfiguration.class))
                    .withUserConfiguration(MockRedisConnectionFactoryConfig.class);

    @Test
    void redisTemplateBeanCreatedWhenRedisAlgorithmSelected() {
        contextRunner
                .withPropertyValues("rate.limiter.algorithm=REDIS_TOKEN_BUCKET")
                .run(context -> assertThat(context).hasSingleBean(RedisTemplate.class));
    }

    @Test
    void redisTemplateNotCreatedForNonRedisAlgorithm() {
        contextRunner
                .withPropertyValues("rate.limiter.algorithm=IN_MEMORY_FIXED_WINDOW")
                .run(context -> assertThat(context).doesNotHaveBean(RedisTemplate.class));
    }

    // Only mock the connection factory, do NOT define RedisTemplate here
    @Configuration(proxyBeanMethods = false)
    static class MockRedisConnectionFactoryConfig {

        @Bean
        public RedisConnectionFactory redisConnectionFactory() {
            return mock(RedisConnectionFactory.class);
        }
    }
}
