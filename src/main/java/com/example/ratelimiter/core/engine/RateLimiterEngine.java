package com.example.ratelimiter.core.engine;

import org.springframework.stereotype.Component;

import com.example.ratelimiter.config.rule.RateLimiterRuleConfig;
import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.key.impl.RuleBasedKeyResolver;
import com.example.ratelimiter.core.registry.RateLimiterRegistry;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterRule;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Component
public class RateLimiterEngine {

    private final RuleBasedKeyResolver ruleBasedKeyResolver;
    private final RuntimeRateLimiterRule runtimeRules;
    private final RateLimiterRegistry limiterRegistry;

    public RateLimitDecision allow(RateLimitContext context) {

        for (RateLimiterRuleConfig rule : runtimeRules.snapshot().rules()) {

            RateLimitScope scope = ruleBasedKeyResolver.resolve(context, rule);

            RateLimiter limiter = limiterRegistry.get(rule.getAlgorithm());

            if (!limiter.isAllowed(scope)) {
                return RateLimitDecision.block(
                    rule.getName(),
                    rule.getAlgorithm()
                );
            }
        }

        return RateLimitDecision.allow();
    }
}
