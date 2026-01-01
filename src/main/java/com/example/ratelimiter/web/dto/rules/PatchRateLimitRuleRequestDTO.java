package com.example.ratelimiter.web.dto.rules;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PatchRateLimitRuleRequestDTO {

    private RateLimiterAlgorithm algorithm;

    // FIXED WINDOW
    private Integer windowSeconds;
    private Integer maxRequests;

    // TOKEN BUCKET
    private Integer capacity;
    private Integer refillRatePerSecond;

    private Boolean enabled;
}

