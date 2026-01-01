package com.example.ratelimiter.web.dto.global;


import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class RateLimiterConfigResponseDTO {
    private int capacity;
    private double refillRatePerSecond;
    private int windowSeconds;
    private int maxRequests;
    private RateLimiterAlgorithm algorithm;
    private boolean enabled;
}
