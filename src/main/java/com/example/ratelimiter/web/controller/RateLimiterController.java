package com.example.ratelimiter.web.controller;

import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.RateLimitDecision;
import com.example.ratelimiter.core.adapter.RateLimitHeaderWriter;
import com.example.ratelimiter.core.service.RateLimiterService;
import com.example.ratelimiter.web.dto.RateLimitContextDTO;
import com.example.ratelimiter.web.dto.global.PatchRateLimiterRequestDTO;
import com.example.ratelimiter.web.dto.global.RateLimiterConfigResponseDTO;
import com.example.ratelimiter.web.dto.global.UpdateRateLimiterRequestDTO;
import com.example.ratelimiter.web.service.RateLimiterServiceWeb;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/ratelimiter")
public class RateLimiterController {

    private final RateLimiterServiceWeb rateLimiterService;
    private final RateLimiterService rateLimiter;

    @PostMapping("/limits")
    public ResponseEntity<String> checkRateLimit(@Valid @RequestBody RateLimitContextDTO dto) {

        RateLimitContext ctx = new RateLimitContext(
                dto.getPrincipal(),
                dto.getIp(),
                dto.getUserId(),
                dto.getPath(),
                dto.getMethod()
        );

        RateLimitDecision decision = rateLimiter.allow(ctx);

        HttpHeaders headers = RateLimitHeaderWriter.toHeaders(decision);

        return decision.allowed()
                ? ResponseEntity.ok().headers(headers).body("Allowed")
                : ResponseEntity.status(429).headers(headers).body("Rate limit exceeded");
    }

    @GetMapping("/config")
    public ResponseEntity<RateLimiterConfigResponseDTO> getCurrentConfig() {
        return ResponseEntity.ok(rateLimiterService.getCurrentConfig());
    }

    @PutMapping("/config")
    public ResponseEntity<RateLimiterConfigResponseDTO> updateRateLimiter(
            @Valid @RequestBody UpdateRateLimiterRequestDTO request) {
        return ResponseEntity.ok(rateLimiterService.updateConfig(request));
    }

    @PatchMapping("/config")
    public ResponseEntity<RateLimiterConfigResponseDTO> patchRateLimiter(
            @RequestBody PatchRateLimiterRequestDTO request) {
        return ResponseEntity.ok(rateLimiterService.patchConfig(request));
    }
}
