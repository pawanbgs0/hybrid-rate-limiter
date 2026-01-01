package com.example.ratelimiter.autoconfigure.rule;

import com.example.ratelimiter.autoconfigure.constants.DefaultRuleCatalog;
import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.autoconfigure.constants.RuleType;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RateLimiterRuleConfig {

    private final String name;
    private final RuleType type;
    private final RateLimiterAlgorithm algorithm;

    private final int windowSeconds;
    private final int maxRequests;

    private final int capacity;
    private final double refillRatePerSecond;

    public RateLimiterRuleConfig(
            String name,
            RuleType type,
            RateLimiterAlgorithm algorithm,
            int windowSeconds,
            int maxRequests,
            int capacity,
            double refillRatePerSecond
    ) {
        this.name = name;
        this.type = type != null
                ? type
                : DefaultRuleCatalog.defaultTypeFor(name);

        this.algorithm = algorithm;
        this.windowSeconds = windowSeconds;
        this.maxRequests = maxRequests;
        this.capacity = capacity;
        this.refillRatePerSecond = refillRatePerSecond;
    }
}