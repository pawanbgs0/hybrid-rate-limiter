package com.example.ratelimiter.autoconfigure.redis;

import org.springframework.context.annotation.Bean;

import java.util.List;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.data.redis.serializer.GenericToStringSerializer;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.scripting.support.ResourceScriptSource;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.autoconfigure.constants.RateLimiterConfigConstants;

@AutoConfiguration
@ConditionalOnClass(RedisTemplate.class)
@ConditionalOnProperty(name = RateLimiterConfigConstants.ALGO_CONFIG_KEY_NAME, havingValue = RateLimiterAlgorithm.REDIS_TOKEN_BUCKET_STRING)
public class RedisRateLimiterAutoConfiguration {

    @Bean
    public RedisTemplate<String, Object> redisTemplate(
            RedisConnectionFactory connectionFactory) {

        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new GenericToStringSerializer<>(Object.class));
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setHashValueSerializer(new GenericToStringSerializer<>(Object.class));

        template.afterPropertiesSet();
        return template;
    }

    @Bean
    public RedisScript<List<Long>> tokenBucketRedisScript() {
        DefaultRedisScript<List<Long>> script = new DefaultRedisScript<>();
        script.setScriptSource(
                new ResourceScriptSource(
                        new ClassPathResource(RateLimiterConfigConstants.REDIS_TOKEN_BUCKET_LUA_SCRIPT_PATH)));

        // Only unavoidable unchecked cast, safely suppressed
        @SuppressWarnings("unchecked")
        Class<List<Long>> resultType = (Class<List<Long>>) (Class<?>) List.class;

        script.setResultType(resultType);
        return script;
    }
}
