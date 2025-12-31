package com.example.ratelimiter.core.engine;

import com.example.ratelimiter.config.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.config.rule.RateLimiterRuleConfig;
import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.key.impl.RuleBasedKeyResolver;
import com.example.ratelimiter.core.registry.RateLimiterRegistry;
import com.example.ratelimiter.core.snapshot.RateLimiterRuleSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterRule;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RateLimiterEngineTest {

    private RuleBasedKeyResolver keyResolver;
    private RuntimeRateLimiterRule runtimeRules;
    private RateLimiterRegistry registry;
    private RateLimiterEngine engine;

    @BeforeEach
    void setup() {
        keyResolver = Mockito.mock(RuleBasedKeyResolver.class);
        runtimeRules = Mockito.mock(RuntimeRateLimiterRule.class);
        registry = Mockito.mock(RateLimiterRegistry.class);

        engine = new RateLimiterEngine(keyResolver, runtimeRules, registry);
    }

    @Test
    void testAllow_AllRulesPass() {
        RateLimitContext ctx =
                new RateLimitContext("p", "1.1.1.1", "user1", "/api", "GET");

        RateLimiterRuleConfig rule1 = Mockito.mock(RateLimiterRuleConfig.class);
        RateLimiterRuleConfig rule2 = Mockito.mock(RateLimiterRuleConfig.class);
        RateLimitScope scope1 = new RateLimitScope("rule1", "key1");
        RateLimitScope scope2 = new RateLimitScope("rule2", "key2");

        Mockito.when(rule1.getAlgorithm())
                .thenReturn(RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW);
        Mockito.when(rule2.getAlgorithm())
                .thenReturn(RateLimiterAlgorithm.IN_MEMORY_TOKEN_BUCKET);

        RateLimiterRuleSnapshot snapshot = Mockito.mock(RateLimiterRuleSnapshot.class);
        Mockito.when(runtimeRules.snapshot()).thenReturn(snapshot);
        Mockito.when(snapshot.rules()).thenReturn(List.of(rule1, rule2));

        Mockito.when(keyResolver.resolve(ctx, rule1)).thenReturn(scope1);
        Mockito.when(keyResolver.resolve(ctx, rule2)).thenReturn(scope2);

        RateLimiter limiter1 = Mockito.mock(RateLimiter.class);
        RateLimiter limiter2 = Mockito.mock(RateLimiter.class);

        Mockito.when(registry.get(RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW))
                .thenReturn(limiter1);
        Mockito.when(registry.get(RateLimiterAlgorithm.IN_MEMORY_TOKEN_BUCKET))
                .thenReturn(limiter2);

        Mockito.when(limiter1.isAllowed(scope1)).thenReturn(true);
        Mockito.when(limiter2.isAllowed(scope2)).thenReturn(true);

        RateLimitDecision decision = engine.allow(ctx);

        assertTrue(decision.allowed());

        Mockito.verify(limiter1).isAllowed(scope1);
        Mockito.verify(limiter2).isAllowed(scope2);
    }

    @Test
    void testBlock_WhenAnyRuleFails() {
        RateLimitContext ctx =
                new RateLimitContext("p", "1.1.1.1", "user1", "/api", "GET");

        RateLimiterRuleConfig rule1 = Mockito.mock(RateLimiterRuleConfig.class);
        RateLimiterRuleConfig rule2 = Mockito.mock(RateLimiterRuleConfig.class);

        Mockito.when(rule1.getAlgorithm())
                .thenReturn(RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW);
        Mockito.when(rule2.getAlgorithm())
                .thenReturn(RateLimiterAlgorithm.IN_MEMORY_TOKEN_BUCKET);
        
        RateLimitScope scope1 = new RateLimitScope("rule1", "key1");
        RateLimitScope scope2 = new RateLimitScope("rule2", "key2");

        RateLimiterRuleSnapshot snapshot = Mockito.mock(RateLimiterRuleSnapshot.class);
        Mockito.when(runtimeRules.snapshot()).thenReturn(snapshot);
        Mockito.when(snapshot.rules()).thenReturn(List.of(rule1, rule2));

        Mockito.when(keyResolver.resolve(ctx, rule1)).thenReturn(scope1);
        Mockito.when(keyResolver.resolve(ctx, rule2)).thenReturn(scope2);

        RateLimiter limiter1 = Mockito.mock(RateLimiter.class);
        RateLimiter limiter2 = Mockito.mock(RateLimiter.class);

        Mockito.when(registry.get(RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW))
                .thenReturn(limiter1);
        Mockito.when(registry.get(RateLimiterAlgorithm.IN_MEMORY_TOKEN_BUCKET))
                .thenReturn(limiter2);

        Mockito.when(limiter1.isAllowed(scope1)).thenReturn(true);
        Mockito.when(limiter2.isAllowed(scope2)).thenReturn(false);

        RateLimitDecision decision = engine.allow(ctx);

        assertFalse(decision.allowed());

        Mockito.verify(limiter1).isAllowed(scope1);
        Mockito.verify(limiter2).isAllowed(scope2);
    }

    @Test
    void testEmptyRules_AllAllowed() {
        RateLimitContext ctx =
                new RateLimitContext("p", "1.1.1.1", "user1", "/api", "GET");

        RateLimiterRuleSnapshot snapshot = Mockito.mock(RateLimiterRuleSnapshot.class);
        Mockito.when(runtimeRules.snapshot()).thenReturn(snapshot);
        Mockito.when(snapshot.rules()).thenReturn(List.of());

        RateLimitDecision decision = engine.allow(ctx);


        assertTrue(decision.allowed());

        Mockito.verifyNoInteractions(keyResolver);
        Mockito.verifyNoInteractions(registry);
    }
}
