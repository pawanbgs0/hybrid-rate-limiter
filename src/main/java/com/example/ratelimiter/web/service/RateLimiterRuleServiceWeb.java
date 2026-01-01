package com.example.ratelimiter.web.service;

import com.example.ratelimiter.autoconfigure.rule.RateLimiterRuleConfig;
import com.example.ratelimiter.core.snapshot.RateLimiterRuleSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterRule;
import com.example.ratelimiter.web.dto.rules.CreateRateLimitRuleRequestDTO;
import com.example.ratelimiter.web.dto.rules.PatchRateLimitRuleRequestDTO;
import com.example.ratelimiter.web.dto.rules.RateLimitRuleResponseDTO;
import com.example.ratelimiter.web.dto.rules.UpdateRateLimitRuleRequestDTO;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimiterRuleServiceWeb {

    private final RuntimeRateLimiterRule runtimeRuleConfig;

    /*
     * ============================
     * READ
     * ============================
     */

    public List<RateLimitRuleResponseDTO> getAllRules() {
        var snapshot = runtimeRuleConfig.snapshot();
        log.debug("Fetching all rate limit rules");

        return snapshot.rules().stream()
                .map(this::toResponse)
                .toList();
    }

    public RateLimitRuleResponseDTO getRule(String name) {
        var snapshot = runtimeRuleConfig.snapshot();

        var rule = snapshot.rules().stream()
                .filter(r -> r.getName().equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Rate limit rule not found: " + name));

        return toResponse(rule);
    }

    /*
     * ============================
     * CREATE
     * ============================
     */

    public RateLimitRuleResponseDTO createRule(CreateRateLimitRuleRequestDTO request) {
        log.debug("Creating rate limit rule: {}", request);

        var snapshot = runtimeRuleConfig.snapshot();
        var rules = new ArrayList<>(snapshot.rules());

        if (rules.stream().anyMatch(r -> r.getName().equals(request.getName()))) {
            throw new IllegalArgumentException("Rule already exists: " + request.getName());
        }

        var newRule = toRuleConfig(request);
        rules.add(newRule);

        runtimeRuleConfig.update(
                new RateLimiterRuleSnapshot(rules, snapshot.enabled()));

        return toResponse(newRule);
    }

    /*
     * ============================
     * UPDATE (PUT)
     * ============================
     */

    public RateLimitRuleResponseDTO updateRule(
            String name,
            UpdateRateLimitRuleRequestDTO request) {

        log.debug("Updating rate limit rule [{}] via PUT", name);

        var snapshot = runtimeRuleConfig.snapshot();
        var rules = new ArrayList<>(snapshot.rules());

        boolean updated = false;

        for (int i = 0; i < rules.size(); i++) {
            if (rules.get(i).getName().equals(name)) {
                rules.set(i, toRuleConfig(name, request));
                updated = true;
                break;
            }
        }

        if (!updated) {
            throw new IllegalArgumentException("Rate limit rule not found: " + name);
        }

        runtimeRuleConfig.update(
                new RateLimiterRuleSnapshot(rules, snapshot.enabled()));

        return getRule(name);
    }

    /*
     * ============================
     * PATCH
     * ============================
     */

    public RateLimitRuleResponseDTO patchRule(
            String name,
            PatchRateLimitRuleRequestDTO request) {

        log.debug("Patching rate limit rule [{}]", name);

        var snapshot = runtimeRuleConfig.snapshot();
        var rules = new ArrayList<>(snapshot.rules());

        RateLimiterRuleConfig patched = null;

        for (int i = 0; i < rules.size(); i++) {
            var existing = rules.get(i);

            if (!existing.getName().equals(name)) {
                continue;
            }

            patched = merge(existing, request);
            rules.set(i, patched);
            break;
        }

        if (patched == null) {
            throw new IllegalArgumentException("Rate limit rule not found: " + name);
        }

        runtimeRuleConfig.update(
                new RateLimiterRuleSnapshot(rules, snapshot.enabled()));

        return toResponse(patched);
    }

    /*
     * ============================
     * DELETE
     * ============================
     */

    public void deleteRule(String name) {
        log.debug("Deleting rate limit rule [{}]", name);

        var snapshot = runtimeRuleConfig.snapshot();
        var rules = snapshot.rules().stream()
                .filter(r -> !r.getName().equals(name))
                .toList();

        if (rules.size() == snapshot.rules().size()) {
            throw new IllegalArgumentException("Rate limit rule not found: " + name);
        }

        runtimeRuleConfig.update(
                new RateLimiterRuleSnapshot(rules, snapshot.enabled()));
    }

    /*
     * ============================
     * MAPPERS
     * ============================
     */

    private RateLimitRuleResponseDTO toResponse(RateLimiterRuleConfig rule) {
        return RateLimitRuleResponseDTO.builder()
                .name(rule.getName())
                .algorithm(rule.getAlgorithm())
                .windowSeconds(rule.getWindowSeconds())
                .maxRequests(rule.getMaxRequests())
                .capacity(rule.getCapacity())
                .refillRatePerSecond(rule.getRefillRatePerSecond())
                .build();
    }

    private RateLimiterRuleConfig toRuleConfig(CreateRateLimitRuleRequestDTO dto) {
        return RateLimiterRuleConfig.builder()
                .name(dto.getName())
                .algorithm(dto.getAlgorithm())
                .windowSeconds(dto.getWindowSeconds())
                .maxRequests(dto.getMaxRequests())
                .capacity(dto.getCapacity())
                .refillRatePerSecond(dto.getRefillRatePerSecond())
                .build();
    }

    private RateLimiterRuleConfig toRuleConfig(
            String name,
            UpdateRateLimitRuleRequestDTO dto) {

        return RateLimiterRuleConfig.builder()
                .name(name)
                .algorithm(dto.getAlgorithm())
                .windowSeconds(dto.getWindowSeconds())
                .maxRequests(dto.getMaxRequests())
                .capacity(dto.getCapacity())
                .refillRatePerSecond(dto.getRefillRatePerSecond())
                .build();
    }

    private RateLimiterRuleConfig merge(
            RateLimiterRuleConfig existing,
            PatchRateLimitRuleRequestDTO patch) {

        return RateLimiterRuleConfig.builder()
                .name(existing.getName())
                .algorithm(patch.getAlgorithm() != null ? patch.getAlgorithm() : existing.getAlgorithm())
                .windowSeconds(
                        patch.getWindowSeconds() != null ? patch.getWindowSeconds() : existing.getWindowSeconds())
                .maxRequests(patch.getMaxRequests() != null ? patch.getMaxRequests() : existing.getMaxRequests())
                .capacity(patch.getCapacity() != null ? patch.getCapacity() : existing.getCapacity())
                .refillRatePerSecond(patch.getRefillRatePerSecond() != null ? patch.getRefillRatePerSecond()
                        : existing.getRefillRatePerSecond())
                .build();
    }
}
