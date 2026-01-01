package com.example.ratelimiter.core.key;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.autoconfigure.constants.RuleType;
import com.example.ratelimiter.autoconfigure.rule.RateLimiterRuleConfig;
import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.key.impl.RuleBasedKeyResolver;
import com.example.ratelimiter.metrics.RateLimiterMetrics;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RuleBasedKeyResolverTest {

    private RuleBasedKeyResolver resolver;
    private RateLimiterMetrics metrics;

    @BeforeEach
    void setup() {
        resolver = new RuleBasedKeyResolver(metrics);
    }

    @Test
    void testResolveUserKey() {
        RateLimitContext ctx =
            new RateLimitContext("principal", "1.2.3.4", "user123", "/api", "GET");

        RateLimiterRuleConfig rule = RateLimiterRuleConfig.builder()
                .name("USER_LIMIT")
                .type(RuleType.USER)
                .algorithm(RateLimiterAlgorithm.IN_MEMORY_TOKEN_BUCKET)
                .capacity(10)
                .refillRatePerSecond(1.0)
                .build();

        RateLimitScope scope = resolver.resolve(ctx, rule);

        assertEquals("USER_LIMIT", scope.ruleName());
        assertEquals("user123", scope.resolvedKey());
    }



    @Test
    void testResolveIpKey() {
        RateLimitContext ctx =
                new RateLimitContext("principal", "1.2.3.4", "user123", "/api", "GET");

        RateLimiterRuleConfig rule = RateLimiterRuleConfig.builder()
                .name("IP_LIMIT")
                .type(RuleType.IP)
                .algorithm(RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW)
                .windowSeconds(60)
                .maxRequests(100)
                .build();

        RateLimitScope scope = resolver.resolve(ctx, rule);

        assertEquals("IP_LIMIT", scope.ruleName());
        assertEquals("1.2.3.4", scope.resolvedKey());

    }

    @Test
    void testUnknownRuleTypeFailsFast() {
       
        assertThrows(IllegalArgumentException.class, () ->
                RateLimiterRuleConfig.builder()
                        .name("BAD") // unknown → DefaultRuleCatalog throws
                        .algorithm(RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW)
                        .windowSeconds(60)
                        .maxRequests(10)
                        .build()
        );
    }
}
