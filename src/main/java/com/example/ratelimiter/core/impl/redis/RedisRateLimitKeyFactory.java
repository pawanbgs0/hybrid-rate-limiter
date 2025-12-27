package com.example.ratelimiter.core.impl.redis;

import org.springframework.stereotype.Component;

import com.example.ratelimiter.core.key.RateLimitScope;

@Component
public class RedisRateLimitKeyFactory {

    public String counterKey(RateLimitScope scope) {
        return "rl:{" + hashTag(scope) + "}:counter";
    }

    public String windowKey(RateLimitScope scope) {
        return "rl:{" + hashTag(scope) + "}:window";
    }

    public String tokenKey(RateLimitScope scope) {
        return "rl:{" + hashTag(scope) + "}:tokens";
    }

    private String hashTag(RateLimitScope scope) {
        return scope.ruleName() + ":" + scope.resolvedKey();
    }
}

