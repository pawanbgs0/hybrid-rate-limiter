package com.example.ratelimiter.web.dto.rules;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@AllArgsConstructor
@Builder
public class RateLimitRuleResponseDTO {

    private String name;
    private RateLimiterAlgorithm algorithm;

    private Integer windowSeconds;
    private Integer maxRequests;

    private Integer capacity;
    private double refillRatePerSecond;

    private Boolean enabled;
}

