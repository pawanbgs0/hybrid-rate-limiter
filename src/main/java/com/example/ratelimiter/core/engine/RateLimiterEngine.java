package com.example.ratelimiter.core.engine;

import java.util.Objects;

import org.springframework.stereotype.Component;

import com.example.ratelimiter.config.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.config.constants.RateLimiterRuleName;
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

        var snapshot = runtimeRules.snapshot();
        var rules = snapshot.rules();

        if (rules == null || rules.isEmpty()) {
            return RateLimitDecision.allow(
                    RateLimiterRuleName.NO_OP_STRING,
                    RateLimiterAlgorithm.NO_OP,
                    Long.MAX_VALUE,
                    Long.MAX_VALUE,
                    0L);
        }

        RateLimitDecision lastDecision = null;

        for (RateLimiterRuleConfig rule : rules) {

            RateLimitScope scope = ruleBasedKeyResolver.resolve(context, rule);

            RateLimiter limiter = limiterRegistry.get(rule.getAlgorithm());

            RateLimitDecision decision = limiter.isAllowed(scope);

            lastDecision = decision;

            if (!decision.allowed()) {
                return RateLimitDecision.block(
                        rule.getName(),
                        rule.getAlgorithm(),
                        decision.limit(),
                        decision.remaining(),
                        decision.resetEpochSeconds());
            }
        }

        // Return decision derived from the *last evaluated rule*
        return RateLimitDecision.allow(
                Objects.requireNonNull(lastDecision).ruleName(),
                Objects.requireNonNull(lastDecision).algorithm(),
                Objects.requireNonNull(lastDecision).limit(),
                Objects.requireNonNull(lastDecision).remaining(),
                Objects.requireNonNull(lastDecision).resetEpochSeconds());
    }
}