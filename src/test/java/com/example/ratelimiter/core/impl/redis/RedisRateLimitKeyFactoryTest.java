package com.example.ratelimiter.core.impl.redis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.utils.RedisHashSlotUtil;

class RedisRateLimitKeyFactoryTest {

    private final RedisRateLimitKeyFactory factory =
            new RedisRateLimitKeyFactory();

    @Test
    void sameScope_keysMustHashToSameSlot() {
        RateLimitScope scope =
                new RateLimitScope("USER_LIMIT", "USER:123");

        String counter = factory.counterKey(scope);
        String window = factory.windowKey(scope);
        String tokens = factory.tokenKey(scope);

        int slot1 = RedisHashSlotUtil.slot(counter);
        int slot2 = RedisHashSlotUtil.slot(window);
        int slot3 = RedisHashSlotUtil.slot(tokens);

        assertEquals(slot1, slot2);
        assertEquals(slot2, slot3);
    }

    @Test
    void differentRules_shouldNotShareSlot() {
        RateLimitScope userScope =
                new RateLimitScope("USER_LIMIT", "USER:123");

        RateLimitScope apiScope =
                new RateLimitScope("API_LIMIT", "USER:123");

        String userKey = factory.counterKey(userScope);
        String apiKey = factory.counterKey(apiScope);

        int userSlot = RedisHashSlotUtil.slot(userKey);
        int apiSlot = RedisHashSlotUtil.slot(apiKey);

        assertNotEquals(userSlot, apiSlot);
    }

    @Test
    void redisKeyFactory_producesClusterSafeKeys() {
        RateLimitScope scope =
                new RateLimitScope("LOGIN_RULE", "USER:123");

        String counter = factory.counterKey(scope);
        String window  = factory.windowKey(scope);
        String tokens  = factory.tokenKey(scope);

        assertEquals(
            RedisHashSlotUtil.slot(counter),
            RedisHashSlotUtil.slot(window)
        );

        assertEquals(
            RedisHashSlotUtil.slot(counter),
            RedisHashSlotUtil.slot(tokens)
        );
    }

}

