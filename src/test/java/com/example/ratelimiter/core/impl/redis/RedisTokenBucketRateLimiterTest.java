package com.example.ratelimiter.core.impl.redis;

import com.example.ratelimiter.config.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.config.constants.RateLimiterConfigConstants;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;

import org.junit.jupiter.api.BeforeEach;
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
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class RedisTokenBucketRateLimiterTest {

    private RateLimiter limiter;
    private RedisTemplate<String, Object> redisTemplate;

    @Container
    static RedisContainer redis = new RedisContainer();

    static class RedisContainer extends GenericContainer<RedisContainer> {
        RedisContainer() {
            super(DockerImageName.parse(
                RateLimiterConfigConstants.REDIS_IMAGE_NAME + ":" +
                RateLimiterConfigConstants.REDIS_VERSION
            ));
            withExposedPorts(RateLimiterConfigConstants.REDIS_DEFAULT_PORT);
            waitingFor(Wait.forListeningPort());
            withStartupTimeout(Duration.ofSeconds(10));
        }
    }

    @BeforeEach
    void setUp() {
        redisTemplate = createTemplate();

        // Capacity = 5, refill = 1 token per second (0.001 tokens/ms)
        RateLimiterConfigSnapshot snapshot = new RateLimiterConfigSnapshot(
            5,
            1.0 / 1000.0,
            0, 0,
            RateLimiterAlgorithm.REDIS_TOKEN_BUCKET,
            true
        );

        RuntimeRateLimiterConfig runtimeConfig = new RuntimeRateLimiterConfig(snapshot);

        limiter = new RedisTokenBucketRateLimiter(
            runtimeConfig,
            redisTemplate,
            tokenBucketScript()
        );
    }

    private RedisTemplate<String, Object> createTemplate() {
        String host = Objects.requireNonNull(redis.getHost());
        int port = redis.getMappedPort(RateLimiterConfigConstants.REDIS_DEFAULT_PORT);

        LettuceConnectionFactory factory = new LettuceConnectionFactory(host, port);
        factory.afterPropertiesSet();

        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new StringRedisSerializer());
        template.setHashValueSerializer(new StringRedisSerializer());
        template.afterPropertiesSet();

        return template;
    }

    private DefaultRedisScript<Long> tokenBucketScript() {
        String lua = """
            local key = KEYS[1]
            local now = tonumber(ARGV[1])
            local refill_rate = tonumber(ARGV[2])
            local capacity = tonumber(ARGV[3])

            local data = redis.call("HMGET", key, "tokens", "ts")
            local tokens = tonumber(data[1]) or capacity
            local ts = tonumber(data[2]) or now

            local elapsed = math.max(0, now - ts)
            tokens = math.min(capacity, tokens + elapsed * refill_rate)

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
        script.setScriptText(lua);
        script.setResultType(Long.class);
        return script;
    }

    @Test
    void doesNotAllowMoreThanCapacity() {
        int allowed = 0;

        for (int i = 0; i < 10; i++) {
            if (limiter.isAllowed("user-capacity")) {
                allowed++;
            }
        }

        assertEquals(5, allowed);
    }

    @Test
    void allowsRefillAfterTimePasses() throws InterruptedException {
        String key = "user-refill";

        // Drain bucket
        for (int i = 0; i < 5; i++) {
            assertTrue(limiter.isAllowed(key));
        }

        // Bucket empty
        assertTrue(!limiter.isAllowed(key));

        // Wait for 1 token (1 second)
        Thread.sleep(1100);

        assertTrue(limiter.isAllowed(key));
    }
}
