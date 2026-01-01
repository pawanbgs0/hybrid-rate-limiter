package com.example.ratelimiter.core.engine;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.autoconfigure.rule.RateLimiterRuleConfig;
import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.key.impl.RuleBasedKeyResolver;
import com.example.ratelimiter.core.registry.RateLimiterRegistry;
import com.example.ratelimiter.core.snapshot.RateLimiterRuleSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterRule;
import com.example.ratelimiter.metrics.RateLimiterMetrics;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class RateLimiterEngineTest {

	private RuleBasedKeyResolver keyResolver;
	private RuntimeRateLimiterRule runtimeRules;
	private RuntimeRateLimiterConfig globalConfig;
	private RateLimiterRegistry registry;
	private RateLimiterEngine engine;
	private RateLimiterMetrics metrics;

	@BeforeEach
	void setup() {
		keyResolver = Mockito.mock(RuleBasedKeyResolver.class);
		runtimeRules = Mockito.mock(RuntimeRateLimiterRule.class);
		globalConfig = Mockito.mock(RuntimeRateLimiterConfig.class);
		registry = Mockito.mock(RateLimiterRegistry.class);
		metrics = Mockito.mock(RateLimiterMetrics.class);

		// Mock globalConfig.snapshot() properly
		var configSnapshot = Mockito.mock(com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot.class);
		Mockito.when(configSnapshot.failOpen()).thenReturn(true);
		Mockito.when(globalConfig.snapshot()).thenReturn(configSnapshot);

		engine = new RateLimiterEngine(keyResolver, runtimeRules, globalConfig, registry, metrics);
	}


	@Test
	void testAllow_AllRulesPass() {

		RateLimitContext ctx =
				new RateLimitContext("p", "1.1.1.1", "user1", "/api", "GET");

		RateLimiterRuleConfig rule1 = Mockito.mock(RateLimiterRuleConfig.class);
		RateLimiterRuleConfig rule2 = Mockito.mock(RateLimiterRuleConfig.class);

		Mockito.when(rule1.getName()).thenReturn("rule1");
		Mockito.when(rule2.getName()).thenReturn("rule2");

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

		long reset = System.currentTimeMillis() / 1000 + 60;

		Mockito.when(limiter1.isAllowed(scope1))
				.thenReturn(RateLimitDecision.allow(
						"rule1",
						RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW,
						10,
						10,
						reset
				));

		Mockito.when(limiter2.isAllowed(scope2))
				.thenReturn(RateLimitDecision.allow(
						"rule2",
						RateLimiterAlgorithm.IN_MEMORY_TOKEN_BUCKET,
						20,
						20,
						reset
				));

		RateLimitDecision decision = engine.allow(ctx);

		assertTrue(decision.allowed());

		Mockito.verify(limiter1).isAllowed(scope1);
		Mockito.verify(limiter2).isAllowed(scope2);
	}

	@Test
	void testBlock_WhenAnyRuleFails() {
		RateLimitContext ctx = new RateLimitContext("p", "1.1.1.1", "user1", "/api", "GET");

		// Mock rules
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

		// Mock limiters
		RateLimiter limiter1 = Mockito.mock(RateLimiter.class);
		RateLimiter limiter2 = Mockito.mock(RateLimiter.class);

		Mockito.when(registry.get(RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW))
				.thenReturn(limiter1);
		Mockito.when(registry.get(RateLimiterAlgorithm.IN_MEMORY_TOKEN_BUCKET))
				.thenReturn(limiter2);

		Mockito.when(limiter1.isAllowed(scope1))
				.thenReturn(RateLimitDecision.allow("rule1",
						RateLimiterAlgorithm.IN_MEMORY_FIXED_WINDOW,
						10,
						5,
						System.currentTimeMillis() / 1000 + 30));
		Mockito.when(limiter2.isAllowed(scope2))
				.thenReturn(RateLimitDecision.block(
						"rule2",
						RateLimiterAlgorithm.IN_MEMORY_TOKEN_BUCKET,
						20,
						0,
						System.currentTimeMillis() / 1000 + 30));

		RateLimitDecision decision = engine.allow(ctx);

		assertFalse(decision.allowed());

		Mockito.verify(limiter1).isAllowed(scope1);
		Mockito.verify(limiter2).isAllowed(scope2);
	}

	@Test
	void testEmptyRules_AllAllowed() {
		RateLimitContext ctx = new RateLimitContext("p", "1.1.1.1", "user1", "/api", "GET");

		RateLimiterRuleSnapshot snapshot = Mockito.mock(RateLimiterRuleSnapshot.class);
		Mockito.when(runtimeRules.snapshot()).thenReturn(snapshot);
		Mockito.when(snapshot.rules()).thenReturn(List.of());

		RateLimitDecision decision = engine.allow(ctx);

		assertTrue(decision.allowed());

		Mockito.verifyNoInteractions(keyResolver);
		Mockito.verifyNoInteractions(registry);
	}
}
