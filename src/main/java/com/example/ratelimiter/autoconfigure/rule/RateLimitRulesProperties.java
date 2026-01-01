package com.example.ratelimiter.autoconfigure.rule;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import com.example.ratelimiter.autoconfigure.constants.RateLimiterAlgorithm;
import com.example.ratelimiter.autoconfigure.constants.RateLimiterConfigConstants;
import com.example.ratelimiter.autoconfigure.constants.RateLimiterRuleName;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = RateLimiterConfigConstants.CONFIGURATION_RULES_KEY_PREFIX)
public class RateLimitRulesProperties {

    @Valid
    private List<RuleProperties> rules = new ArrayList<>();

    @NotNull(message = "enabled flag must be specified")
    private boolean enabled;

    @Getter
    @Setter
    public static class RuleProperties {

        @NotNull(message = "Rule name must be specified")
        private RateLimiterRuleName name;

        private RateLimiterAlgorithm algorithm;

        @Positive(message = "windowSeconds must be positive")
        private Integer windowSeconds;

        @Positive(message = "maxRequests must be positive")
        private Integer maxRequests;

        @Positive(message = "capacity must be positive")
        private Integer capacity;

        @Positive(message = "refillRatePerSecond must be positive")
        private Double refillRatePerSecond;
    }
}
