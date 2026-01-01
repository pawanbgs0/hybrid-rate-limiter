package com.example.ratelimiter.core.key;

import java.util.Objects;

import com.example.ratelimiter.autoconfigure.constants.RuleName;

public record RateLimitScope(
        String ruleName,
        String resolvedKey
) {

    public static RateLimitScope of(String ruleName, String resolvedKey) {
        Objects.requireNonNull(ruleName, "ruleName must not be null");
        Objects.requireNonNull(resolvedKey, "resolvedKey must not be null");
        return new RateLimitScope(ruleName, resolvedKey);
    }

    public static RateLimitScope global(String ip) {
        Objects.requireNonNull(ip, "IP must not be null for global limiting");
        return new RateLimitScope(RuleName.GLOBAL.name(), ip);
    }

    @Override
    public String toString() {
        return ruleName + ":" + resolvedKey;
    }
}
