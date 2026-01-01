package com.example.ratelimiter.core.impl.redis;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.autoconfigure.constants.RateLimiterConfigConstants;
import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.metrics.RateLimiterMetrics;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.containers.wait.strategy.Wait;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;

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
            withStartupTimeout(Duration.ofSeconds(30));
        }
    }

    @BeforeEach
    void setUp() throws InterruptedException {
        // Small wait to ensure Redis is fully ready
        Thread.sleep(200);

        redisTemplate = createTemplate();

        // Capacity = 5, refill = 1 token per second (0.001 tokens/ms)
        RateLimiterConfigSnapshot snapshot = new RateLimiterConfigSnapshot(
            5,
            1.0 / 1000.0,
            0, 0,
            RateLimiterAlgorithm.REDIS_TOKEN_BUCKET,
            true,
            false
        );

        RuntimeRateLimiterConfig runtimeConfig = new RuntimeRateLimiterConfig(snapshot);
        RedisRateLimitKeyFactory keyFactory = new RedisRateLimitKeyFactory();
        RateLimiterMetrics metrics = mock(RateLimiterMetrics.class);

        RedisScript<List<Long>> script = tokenBucketScript();

        limiter = new RedisTokenBucketRateLimiter(
            runtimeConfig,
            redisTemplate,
            script,
            keyFactory,
            metrics
        );
    }

    private RedisTemplate<String, Object> createTemplate() {
        String host = Objects.requireNonNull(redis.getHost());
        int port = redis.getMappedPort(RateLimiterConfigConstants.REDIS_DEFAULT_PORT);

        LettuceConnectionFactory factory = new LettuceConnectionFactory(host, port);
        factory.setValidateConnection(true); // Ensure Lettuce validates connection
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

    private RedisScript<List<Long>> tokenBucketScript() {
        String lua = """
            local key = KEYS[1]
            local now = tonumber(ARGV[1])
            local refill_rate = tonumber(ARGV[2])
            local capacity = tonumber(ARGV[3])
            local expiration = tonumber(ARGV[4])

            if capacity <= 0 or refill_rate <= 0 then
                return {1, capacity, now + math.ceil(1 / refill_rate)}
            end

            local data = redis.call("HMGET", key, "tokens", "ts")
            local tokens = tonumber(data[1]) or capacity
            local ts = tonumber(data[2]) or now

            local elapsed = math.max(0, now - ts)
            local refill = elapsed * refill_rate
            tokens = math.min(capacity, tokens + refill)

            local allowed = 0
            if tokens >= 1 then
                tokens = tokens - 1
                allowed = 1
            end

            local reset_ms = now
            if tokens < 1 then
                reset_ms = now + math.ceil((1 - tokens) / refill_rate)
            end

            redis.call("HSET", key, "tokens", tokens, "ts", now)
            redis.call("PEXPIRE", key, expiration)

            return {allowed, tokens, reset_ms}
            """;

        DefaultRedisScript<List<Long>> script = new DefaultRedisScript<>();
        script.setScriptText(lua);

        @SuppressWarnings("unchecked")
        Class<List<Long>> resultType = (Class<List<Long>>) (Class<?>) List.class;
        script.setResultType(resultType);

        return script;
    }

    @Test
    void doesNotAllowMoreThanCapacity() {
        int allowedCount = 0;
        RateLimitScope scope = new RateLimitScope("test-rule", "user-capacity");

        for (int i = 0; i < 10; i++) {
            RateLimitDecision decision = limiter.isAllowed(scope);
            if (decision.allowed()) {
                allowedCount++;
            }
        }

        assertEquals(5, allowedCount); // Only 5 tokens allowed
    }

    @Test
    void allowsRefillAfterTimePasses() throws InterruptedException {
        RateLimitScope scope = new RateLimitScope("test-rule", "user-refill");

        // Drain bucket
        for (int i = 0; i < 5; i++) {
            assertTrue(limiter.isAllowed(scope).allowed());
        }

        // Bucket empty
        assertFalse(limiter.isAllowed(scope).allowed());

        // Wait 1 second → 1 token should refill
        Thread.sleep(1100);

        assertTrue(limiter.isAllowed(scope).allowed());
    }
}
