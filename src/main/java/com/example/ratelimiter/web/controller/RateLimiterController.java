package com.example.ratelimiter.web.controller;

import com.example.ratelimiter.core.RateLimiter;
import com.example.ratelimiter.web.dto.PatchRateLimiterRequestDTO;
import com.example.ratelimiter.web.dto.RateLimiterConfigResponseDTO;
import com.example.ratelimiter.web.dto.UpdateRateLimiterRequestDTO;
import com.example.ratelimiter.web.service.RateLimiterServiceWeb;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/ratelimiter")
public class RateLimiterController {

    private final RateLimiter rateLimiter;
    private final RateLimiterServiceWeb rateLimiterService;

    @GetMapping("/limits/{key}")
    public ResponseEntity<String> checkRateLimit(@PathVariable String key) {
        return rateLimiter.isAllowed(key)
                ? ResponseEntity.ok("Allowed")
                : ResponseEntity.status(429).body("Rate limit exceeded");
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
