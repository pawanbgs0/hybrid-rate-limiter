package com.example.ratelimiter.web.adapter;

import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.adapter.RateLimitHeaderWriter;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RateLimitHeaderWriterTest {

    @Test
    void shouldWriteAllHeadersWhenAllowed() {
        long resetEpoch = Instant.now().getEpochSecond() + 60;
        RateLimitDecision decision = new RateLimitDecision(
                true,
                "IP_LIMIT",
                null,
                100,
                90,
                resetEpoch
        );

        HttpHeaders headers = RateLimitHeaderWriter.toHeaders(decision);

        assertEquals("100", headers.getFirst("X-RateLimit-Limit"));
        assertEquals("90", headers.getFirst("X-RateLimit-Remaining"));
        assertEquals(String.valueOf(resetEpoch), headers.getFirst("X-RateLimit-Reset"));
        assertNull(headers.getFirst("Retry-After"));
    }

    @Test
    void shouldWriteRetryAfterWhenBlocked() {
        long resetEpoch = Instant.now().getEpochSecond() + 30;
        RateLimitDecision decision = new RateLimitDecision(
                false,
                "USER_LIMIT",
                null,
                10,
                0,
                resetEpoch
        );

        HttpHeaders headers = RateLimitHeaderWriter.toHeaders(decision);

        assertEquals("10", headers.getFirst("X-RateLimit-Limit"));
        assertEquals("0", headers.getFirst("X-RateLimit-Remaining"));
        assertEquals(String.valueOf(resetEpoch), headers.getFirst("X-RateLimit-Reset"));

        long retryAfter = Long.parseLong(headers.getFirst("Retry-After"));
        assertTrue(retryAfter >= 29 && retryAfter <= 30, "Retry-After should be correct");
    }
}
