package com.example.ratelimiter.core.impl.redis;

import com.example.ratelimiter.config.RateLimiterConfigConstants;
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
import java.util.Objects;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class RedisTokenBucketRateLimiterTest {

    @Container
    static RedisContainer redis = new RedisContainer();

    static class RedisContainer extends GenericContainer<RedisContainer> {

        RedisContainer() {
            super(DockerImageName.parse(
                    RateLimiterConfigConstants.REDIS_IMAGE_NAME + ":" + RateLimiterConfigConstants.REDIS_VERSION));
            withExposedPorts(RateLimiterConfigConstants.REDIS_DEFAULT_PORT);
            waitingFor(Wait.forListeningPort());
            withStartupTimeout(Duration.ofSeconds(10));
        }
    }

    private RedisTemplate<String, Object> createTemplate() {
        
        String host = Objects.requireNonNull(
                redis.getHost(),
                "Redis container host must not be null");

        LettuceConnectionFactory connectionFactory = new LettuceConnectionFactory(
                host,
                redis.getMappedPort(RateLimiterConfigConstants.REDIS_DEFAULT_PORT));

        connectionFactory.afterPropertiesSet();

        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        // REQUIRED for Lua + Redis correctness
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new StringRedisSerializer());
        template.setHashValueSerializer(new StringRedisSerializer());

        template.afterPropertiesSet();

        Runtime.getRuntime().addShutdownHook(
                new Thread(connectionFactory::destroy));

        return template;
    }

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

    @Test
    void doesNotAllowMoreThanCapacity() {
        RedisTemplate<String, Object> redisTemplate = createTemplate();

        double tokensPerMillisecond = 1.0 / 1000.0;

        RateLimiter limiter = new RedisTokenBucketRateLimiter(
                redisTemplate,
                tokenBucketScript(),
                5,
                tokensPerMillisecond);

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

        double tokensPerMillisecond = 1.0 / 1000.0;

        RateLimiter limiter = new RedisTokenBucketRateLimiter(
                redisTemplate,
                tokenBucketScript(),
                1,
                tokensPerMillisecond);

        assertTrue(limiter.isAllowed("user-refill"),
                "First request must be allowed");

        Thread.sleep(1100);

        assertTrue(limiter.isAllowed("user-refill"),
                "Token should be refilled after wait");
    }
}
