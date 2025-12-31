package com.example.ratelimiter.core.service;

import com.example.ratelimiter.config.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.config.constants.RuleName;
import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.engine.RateLimiterEngine;
import com.example.ratelimiter.core.impl.NoOpRateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RateLimiterRuleSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterRule;
import com.example.ratelimiter.metrics.RateLimiterMetrics;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class RateLimiterServiceTest {

    private RateLimiterService service;

    private RateLimiter globalLimiter;
    private NoOpRateLimiter noOpLimiter;
    private RateLimiterEngine ruleEngine;
    private RuntimeRateLimiterConfig globalConfig;
    private RuntimeRateLimiterRule ruleConfig;
    RateLimiterMetrics metrics;

    @BeforeEach
    void setup() {
        globalLimiter = Mockito.mock(RateLimiter.class);
        noOpLimiter = Mockito.mock(NoOpRateLimiter.class);
        ruleEngine = Mockito.mock(RateLimiterEngine.class);
        globalConfig = Mockito.mock(RuntimeRateLimiterConfig.class);
        ruleConfig = Mockito.mock(RuntimeRateLimiterRule.class);
        metrics = Mockito.mock(RateLimiterMetrics.class);

        service = new RateLimiterService(
                globalLimiter,
                noOpLimiter,
                ruleEngine,
                globalConfig,
                ruleConfig,
                metrics);
    }

    @Test
    void testNoOpWhenGlobalDisabled() {
        RateLimitContext ctx = new RateLimitContext("p", "1.1.1.1", "user1", "/api", "GET");

        RateLimiterConfigSnapshot snapshot = Mockito.mock(RateLimiterConfigSnapshot.class);
        Mockito.when(globalConfig.snapshot()).thenReturn(snapshot);
        Mockito.when(snapshot.enabled()).thenReturn(false);

        Mockito.when(noOpLimiter.isAllowed(null)).thenReturn(true);

        boolean allowed = service.allow(ctx);
        assertTrue(allowed);

        Mockito.verify(noOpLimiter).isAllowed(null);
        Mockito.verifyNoInteractions(globalLimiter);
        Mockito.verifyNoInteractions(ruleEngine);
    }

    @Test
    void testGlobalLimiterOnlyWhenRuleDisabled() {

        RateLimitContext ctx = new RateLimitContext("p", "1.1.1.1", "user1", "/api", "GET");

        RateLimiterConfigSnapshot globalSnapshot = Mockito.mock(RateLimiterConfigSnapshot.class);
        Mockito.when(globalConfig.snapshot()).thenReturn(globalSnapshot);
        Mockito.when(globalSnapshot.enabled()).thenReturn(true);
        Mockito.when(globalSnapshot.algorithm())
                .thenReturn(RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW);

        RateLimiterRuleSnapshot ruleSnapshot = Mockito.mock(RateLimiterRuleSnapshot.class);
        Mockito.when(ruleConfig.snapshot()).thenReturn(ruleSnapshot);
        Mockito.when(ruleSnapshot.enabled()).thenReturn(false);

        Mockito.when(globalLimiter.isAllowed(Mockito.any(RateLimitScope.class)))
                .thenReturn(true);

        boolean allowed = service.allow(ctx);
        assertTrue(allowed);

        Mockito.verify(globalLimiter)
                .isAllowed(Mockito.argThat(scope -> scope.ruleName().equals(RuleName.GLOBAL.name())
                        && scope.resolvedKey().equals("1.1.1.1")));

        Mockito.verifyNoInteractions(noOpLimiter);
        Mockito.verifyNoInteractions(ruleEngine);
    }

    @Test
    void testRuleEngineCalledWhenRuleEnabled() {
        RateLimitContext ctx = new RateLimitContext("p", "1.1.1.1", "user1", "/api", "GET");

        RateLimiterConfigSnapshot globalSnapshot = Mockito.mock(RateLimiterConfigSnapshot.class);
        Mockito.when(globalConfig.snapshot()).thenReturn(globalSnapshot);
        Mockito.when(globalSnapshot.enabled()).thenReturn(true);
        Mockito.when(globalSnapshot.algorithm())
           .thenReturn(RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW);

        RateLimiterRuleSnapshot ruleSnapshot = Mockito.mock(RateLimiterRuleSnapshot.class);
        Mockito.when(ruleConfig.snapshot()).thenReturn(ruleSnapshot);
        Mockito.when(ruleSnapshot.enabled()).thenReturn(true);

        RateLimitDecision decision = new RateLimitDecision(true, "RULE1", RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW);

        Mockito.when(ruleEngine.allow(ctx)).thenReturn(decision);

        boolean allowed = service.allow(ctx);
        assertTrue(allowed);

        Mockito.verify(ruleEngine).allow(ctx);
        Mockito.verifyNoInteractions(globalLimiter);
        Mockito.verifyNoInteractions(noOpLimiter);
    }

    @Test
    void testBlockFromRuleEngine() {
        RateLimitContext ctx = new RateLimitContext("p", "1.1.1.1", "user1", "/api", "GET");

        RateLimiterConfigSnapshot globalSnapshot = Mockito.mock(RateLimiterConfigSnapshot.class);
        Mockito.when(globalConfig.snapshot()).thenReturn(globalSnapshot);
        Mockito.when(globalSnapshot.enabled()).thenReturn(true);

        RateLimiterRuleSnapshot ruleSnapshot = Mockito.mock(RateLimiterRuleSnapshot.class);
        Mockito.when(ruleConfig.snapshot()).thenReturn(ruleSnapshot);
        Mockito.when(ruleSnapshot.enabled()).thenReturn(true);

        RateLimitDecision decision = new RateLimitDecision(false, "RULE1", RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW);

        Mockito.when(ruleEngine.allow(ctx)).thenReturn(decision);

        boolean allowed = service.allow(ctx);
        assertFalse(allowed);

        Mockito.verify(ruleEngine).allow(ctx);
    }

    @Test
    void testAllow_GlobalDisabled() {
        RateLimitContext ctx = new RateLimitContext("p", "ip", "u", "/path", "GET");

        RateLimiterConfigSnapshot snapshot = Mockito.mock(RateLimiterConfigSnapshot.class);
        Mockito.when(globalConfig.snapshot()).thenReturn(snapshot);
        Mockito.when(snapshot.enabled()).thenReturn(false);

        Mockito.when(noOpLimiter.isAllowed(null)).thenReturn(true);

        boolean allowed = service.allow(ctx);
        assertTrue(allowed);
    }

    @Test
    void testAllow_GlobalOnly_NoRules() {

        RateLimitContext ctx = new RateLimitContext("p", "ip", "u", "/path", "GET");

        RateLimiterConfigSnapshot globalSnapshot = Mockito.mock(RateLimiterConfigSnapshot.class);
        Mockito.when(globalConfig.snapshot()).thenReturn(globalSnapshot);
        Mockito.when(globalSnapshot.enabled()).thenReturn(true);
        Mockito.when(globalSnapshot.algorithm())
                .thenReturn(RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW);

        RateLimiterRuleSnapshot ruleSnapshot = Mockito.mock(RateLimiterRuleSnapshot.class);
        Mockito.when(ruleConfig.snapshot()).thenReturn(ruleSnapshot);
        Mockito.when(ruleSnapshot.enabled()).thenReturn(false);

        Mockito.when(globalLimiter.isAllowed(Mockito.any(RateLimitScope.class)))
                .thenReturn(true);

        boolean allowed = service.allow(ctx);

        assertTrue(allowed);

        Mockito.verify(globalLimiter)
                .isAllowed(Mockito.any(RateLimitScope.class));
    }

    @Test
    void testAllow_RuleBased() {
        RateLimitContext ctx = new RateLimitContext("p", "ip", "u", "/path", "GET");

        RateLimiterConfigSnapshot globalSnapshot = Mockito.mock(RateLimiterConfigSnapshot.class);
        Mockito.when(globalConfig.snapshot()).thenReturn(globalSnapshot);
        Mockito.when(globalSnapshot.enabled()).thenReturn(true);

        RateLimiterRuleSnapshot ruleSnapshot = Mockito.mock(RateLimiterRuleSnapshot.class);
        Mockito.when(ruleConfig.snapshot()).thenReturn(ruleSnapshot);
        Mockito.when(ruleSnapshot.enabled()).thenReturn(true);

        RateLimitDecision decision = new RateLimitDecision(true, "RULE1", RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW);

        Mockito.when(ruleEngine.allow(ctx)).thenReturn(decision);

        boolean allowed = service.allow(ctx);
        assertTrue(allowed);

        Mockito.verify(ruleEngine).allow(ctx);
    }

    @Test
    void testBlock_RuleBased() {
        RateLimitContext ctx = new RateLimitContext("p", "ip", "u", "/path", "GET");

        RateLimiterConfigSnapshot globalSnapshot = Mockito.mock(RateLimiterConfigSnapshot.class);
        Mockito.when(globalConfig.snapshot()).thenReturn(globalSnapshot);
        Mockito.when(globalSnapshot.enabled()).thenReturn(true);

        RateLimiterRuleSnapshot ruleSnapshot = Mockito.mock(RateLimiterRuleSnapshot.class);
        Mockito.when(ruleConfig.snapshot()).thenReturn(ruleSnapshot);
        Mockito.when(ruleSnapshot.enabled()).thenReturn(true);

        RateLimitDecision decision = new RateLimitDecision(false, "RULE1", RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW);
        Mockito.when(ruleEngine.allow(ctx)).thenReturn(decision);

        boolean allowed = service.allow(ctx);
        assertFalse(allowed);

        Mockito.verify(ruleEngine).allow(ctx);
    }

}
