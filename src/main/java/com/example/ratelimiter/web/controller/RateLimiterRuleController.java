package com.example.ratelimiter.web.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

import com.example.ratelimiter.web.dto.rules.CreateRateLimitRuleRequestDTO;
import com.example.ratelimiter.web.dto.rules.PatchRateLimitRuleRequestDTO;
import com.example.ratelimiter.web.dto.rules.RateLimitRuleResponseDTO;
import com.example.ratelimiter.web.dto.rules.UpdateRateLimitRuleRequestDTO;
import com.example.ratelimiter.web.service.RateLimiterRuleServiceWeb;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/ratelimiter/rules")
public class RateLimiterRuleController {

    private final RateLimiterRuleServiceWeb ruleService;

    @GetMapping
    public ResponseEntity<List<RateLimitRuleResponseDTO>> getAllRules() {
        return ResponseEntity.ok(ruleService.getAllRules());
    }

    @GetMapping("/{name}")
    public ResponseEntity<RateLimitRuleResponseDTO> getRule(
            @PathVariable String name) {
        return ResponseEntity.ok(ruleService.getRule(name));
    }

    @PostMapping
    public ResponseEntity<RateLimitRuleResponseDTO> createRule(
            @Valid @RequestBody CreateRateLimitRuleRequestDTO request) {
        return ResponseEntity.ok(ruleService.createRule(request));
    }

    @PutMapping("/{name}")
    public ResponseEntity<RateLimitRuleResponseDTO> updateRule(
            @PathVariable String name,
            @Valid @RequestBody UpdateRateLimitRuleRequestDTO request) {
        return ResponseEntity.ok(ruleService.updateRule(name, request));
    }

    @PatchMapping("/{name}")
    public ResponseEntity<RateLimitRuleResponseDTO> patchRule(
            @PathVariable String name,
            @RequestBody PatchRateLimitRuleRequestDTO request) {
        return ResponseEntity.ok(ruleService.patchRule(name, request));
    }

    @DeleteMapping("/{name}")
    public ResponseEntity<Void> deleteRule(@PathVariable String name) {
        ruleService.deleteRule(name);
        return ResponseEntity.noContent().build();
    }
}
