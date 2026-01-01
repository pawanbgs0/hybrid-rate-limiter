package com.example.ratelimiter.web.dto.global;


import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;

import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class PatchRateLimiterRequestDTO {
    @Min(1)
    private Integer capacity;

    @Min(0)
    private Double refillRatePerSecond;

    @Min(1)
    private Integer windowSeconds;

    @Min(1)
    private Integer maxRequests;

    private RateLimiterAlgorithm algorithm;

    private Boolean enabled;

    private Boolean failOpen;
}
