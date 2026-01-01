package com.example.ratelimiter.core.adapter;

import java.time.Instant;

import org.springframework.http.HttpHeaders;

import com.example.ratelimiter.core.RateLimitDecision;

import lombok.NoArgsConstructor;

@NoArgsConstructor
public final class RateLimitHeaderWriter {

    public static HttpHeaders toHeaders(RateLimitDecision decision) {
        HttpHeaders headers = new HttpHeaders();

        headers.add("X-RateLimit-Limit", String.valueOf(decision.limit()));
        headers.add("X-RateLimit-Remaining", String.valueOf(decision.remaining()));
        headers.add("X-RateLimit-Reset", String.valueOf(decision.resetEpochSeconds()));

        if (!decision.allowed()) {
            long retryAfter = Math.max(0, decision.resetEpochSeconds() - Instant.now().getEpochSecond());
            headers.add("Retry-After", String.valueOf(retryAfter));
        }

        return headers;
    }
}

