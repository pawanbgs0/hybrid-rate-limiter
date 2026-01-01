package com.example.ratelimiter.web.dto.global;


import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateRateLimiterRequestDTO {
    @Min(1)
    private int capacity;

    @Min(0)
    private double refillRatePerSecond;

    @Min(1)
    private int windowSeconds;

    @Min(1)
    private int maxRequests;

    @NotNull
    private RateLimiterAlgorithm algorithm;

    private boolean enabled;

    private boolean failOpen;
}