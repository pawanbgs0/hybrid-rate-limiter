package com.example.ratelimiter.autoconfigure.rule;

import java.util.List;

import com.example.ratelimiter.autoconfigure.RateLimiterProperties;
import com.example.ratelimiter.core.snapshot.RateLimiterRuleSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterRule;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@EnableConfigurationProperties(RateLimitRulesProperties.class)
@RequiredArgsConstructor
public class RateLimitRulesConfiguration {

    private final RateLimitRulesProperties properties;
    private final RateLimiterProperties defaults;

    @Bean
    public RuntimeRateLimiterRule runtimeRateLimiterRule() {

        List<RateLimiterRuleConfig> resolvedRules =
                properties.getRules()
                        .stream()
                        .map(this::resolveRule)
                        .toList();

        boolean enabled = properties.isEnabled();

        log.debug("Loaded {} rate limiter rules", resolvedRules.size());

        RateLimiterRuleSnapshot initialSnapshot =
                new RateLimiterRuleSnapshot(resolvedRules, enabled);

        return new RuntimeRateLimiterRule(initialSnapshot);
    }   

    private RateLimiterRuleConfig resolveRule(RateLimitRulesProperties.RuleProperties p) {
        return RateLimiterRuleConfig.builder()
                .name(p.getName().name())
                .algorithm(p.getAlgorithm() != null ? p.getAlgorithm() : defaults.getAlgorithm())
                .windowSeconds(p.getWindowSeconds() != null ? p.getWindowSeconds() : defaults.getWindowSeconds())
                .maxRequests(p.getMaxRequests() != null ? p.getMaxRequests() : defaults.getMaxRequests())
                .capacity(p.getCapacity() != null ? p.getCapacity() : defaults.getCapacity())
                .refillRatePerSecond(p.getRefillRatePerSecond() != null ? p.getRefillRatePerSecond() : defaults.getRefillRatePerSecond())
                .build();
    }
}
