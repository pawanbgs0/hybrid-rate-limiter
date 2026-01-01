package com.example.ratelimiter.web.dto.rules;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public abstract class BaseRuleConfigDTO {

    @NotNull
    private RateLimiterAlgorithm algorithm;

    @Min(1)
    private Integer windowSeconds;

    @Min(1)
    private Integer maxRequests;

    @Min(1)
    private Integer capacity;

    @Min(1)
    private Integer refillRatePerSecond;

    @NotNull
    private Boolean enabled;
}
