package com.example.ratelimiter.core.engine;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Component;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.autoconfigure.constants.RateLimiterRuleName;
import com.example.ratelimiter.autoconfigure.rule.RateLimiterRuleConfig;
import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.core.impl.FallbackEnabledRateLimiter;
import com.example.ratelimiter.core.key.RateLimitScope;
import com.example.ratelimiter.core.key.impl.RuleBasedKeyResolver;
import com.example.ratelimiter.core.registry.RateLimiterRegistry;
import com.example.ratelimiter.core.snapshot.RateLimiterRuleSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterRule;
import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.vocabulary.RateLimitStatus;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RequiredArgsConstructor
@Component
@Slf4j
public class RateLimiterEngine {

    private final RuleBasedKeyResolver ruleBasedKeyResolver;
    private final RuntimeRateLimiterRule runtimeRules;
    private final RuntimeRateLimiterConfig globalConfig;
    private final RateLimiterRegistry limiterRegistry;
    private final RateLimiterMetrics metrics;

    public RateLimitDecision allow(RateLimitContext context) {

        RateLimiterRuleSnapshot snapshot = runtimeRules.snapshot();
        List<RateLimiterRuleConfig> rules = snapshot.rules();
        boolean failOpen = globalConfig.snapshot().failOpen();

        // No rules configured → allow all
        if (rules == null || rules.isEmpty()) {
            RateLimitDecision decision = RateLimitDecision.allow(
                    RateLimiterRuleName.NO_OP_STRING,
                    RateLimiterAlgorithm.NO_OP,
                    Long.MAX_VALUE,
                    Long.MAX_VALUE,
                    0L
            );
            metrics.recordDecision(
                    RateLimiterRuleName.NO_OP_STRING,
                    RateLimiterAlgorithm.NO_OP.name(),
                    RateLimitStatus.ALLOWED
            );
            return decision;
        }

        RateLimitDecision lastDecision = null;

        for (RateLimiterRuleConfig rule : rules) {

            RateLimitScope scope = ruleBasedKeyResolver.resolve(context, rule);

            RateLimiter primaryLimiter = limiterRegistry.get(rule.getAlgorithm());

            RateLimiter fallbackLimiter = limiterRegistry.get(RateLimiterAlgorithm.NO_OP);

            FallbackEnabledRateLimiter limiterWithFallback =
                    new FallbackEnabledRateLimiter(primaryLimiter, fallbackLimiter, failOpen);

            RateLimitDecision decision = limiterWithFallback.isAllowed(scope);
            lastDecision = decision;

            metrics.recordDecision(
                    decision.ruleName(),
                    decision.algorithm() != null ? decision.algorithm().name() : RateLimiterAlgorithm.NO_OP.name(),
                    decision.allowed() ? RateLimitStatus.ALLOWED : RateLimitStatus.BLOCKED
            );

            // Block immediately if any rule blocks
            if (!decision.allowed()) {
                return RateLimitDecision.block(
                        decision.ruleName(),
                        decision.algorithm(),
                        decision.limit(),
                        decision.remaining(),
                        decision.resetEpochSeconds()
                );
            }
        }

        // Return decision derived from last evaluated rule
        return RateLimitDecision.allow(
                Objects.requireNonNull(lastDecision).ruleName(),
                Objects.requireNonNull(lastDecision).algorithm(),
                Objects.requireNonNull(lastDecision).limit(),
                Objects.requireNonNull(lastDecision).remaining(),
                Objects.requireNonNull(lastDecision).resetEpochSeconds()
        );
    }
}
