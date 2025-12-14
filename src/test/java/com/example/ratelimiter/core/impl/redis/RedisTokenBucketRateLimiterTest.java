package com.example.ratelimiter.core.impl.redis;

import com.example.ratelimiter.core.RateLimiter;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.containers.wait.strategy.Wait;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class RedisTokenBucketRateLimiterTest {

    // ----------------------------
    // Redis Testcontainer
    // ----------------------------
    @Container
    static GenericContainer<?> redis =
        new GenericContainer<>(DockerImageName.parse("redis:7"))
            .withExposedPorts(6379)
            .waitingFor(Wait.forListeningPort())
            .withStartupTimeout(Duration.ofSeconds(10));

    // ----------------------------
    // RedisTemplate Factory
    // ----------------------------
    private RedisTemplate<String, Object> createTemplate() {
        LettuceConnectionFactory connectionFactory =
            new LettuceConnectionFactory(
                redis.getHost(),
                redis.getMappedPort(6379)
            );

        connectionFactory.afterPropertiesSet();

        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        // ✅ REQUIRED for Lua + Redis correctness
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new StringRedisSerializer());
        template.setHashValueSerializer(new StringRedisSerializer());

        template.afterPropertiesSet();
        return template;
    }

    // ----------------------------
    // Lua Token Bucket Script
    // ----------------------------
    private DefaultRedisScript<Long> tokenBucketScript() {
        String LUA_SCRIPT = """
            local key = KEYS[1]
            local now = tonumber(ARGV[1])
            local refill_rate = tonumber(ARGV[2])
            local capacity = tonumber(ARGV[3])

            local data = redis.call("HMGET", key, "tokens", "ts")
            local tokens = tonumber(data[1])
            local ts = tonumber(data[2])

            if tokens == nil or ts == nil then
                tokens = capacity
                ts = now
            end

            local elapsed = math.max(0, now - ts)
            local refill = math.floor(elapsed * refill_rate)
            tokens = math.min(capacity, tokens + refill)

            local allowed = 0
            if tokens >= 1 then
                tokens = tokens - 1
                allowed = 1
            end

            redis.call("HMSET", key, "tokens", tokens, "ts", now)
            redis.call("PEXPIRE", key, 3600000)

            return allowed
        """;

        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(LUA_SCRIPT);
        script.setResultType(Long.class);
        return script;
    }

    // ----------------------------
    // Tests
    // ----------------------------
    @Test
    void doesNotAllowMoreThanCapacity() {
        RedisTemplate<String, Object> redisTemplate = createTemplate();

        double tokensPerMillisecond = 1.0 / 1000.0; // 1 token / second

        RateLimiter limiter = new RedisTokenBucketRateLimiter(
            redisTemplate,
            tokenBucketScript(),
            5,                      // capacity
            tokensPerMillisecond
        );

        int allowed = 0;
        for (int i = 0; i < 10; i++) {
            if (limiter.isAllowed("user-capacity")) {
                allowed++;
            }
        }

        assertEquals(5, allowed,
            "Should only allow up to bucket capacity immediately");
    }

    @Test
    void allowsRefillAfterTimePasses() throws InterruptedException {
        RedisTemplate<String, Object> redisTemplate = createTemplate();

        double tokensPerMillisecond = 1.0 / 1000.0; // 1 token / second

        RateLimiter limiter = new RedisTokenBucketRateLimiter(
            redisTemplate,
            tokenBucketScript(),
            1,                      // capacity
            tokensPerMillisecond
        );

        // Consume initial token
        assertTrue(limiter.isAllowed("user-refill"),
            "First request must be allowed");

        // Wait for refill
        Thread.sleep(1100);

        // Token should be refilled
        assertTrue(limiter.isAllowed("user-refill"),
            "Token should be refilled after wait");
    }
}
