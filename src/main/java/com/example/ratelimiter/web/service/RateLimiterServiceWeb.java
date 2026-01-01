package com.example.ratelimiter.web.service;

import com.example.ratelimiter.core.snapshot.RateLimiterConfigSnapshot;
import com.example.ratelimiter.core.snapshot.RuntimeRateLimiterConfig;
import com.example.ratelimiter.web.dto.global.PatchRateLimiterRequestDTO;
import com.example.ratelimiter.web.dto.global.RateLimiterConfigResponseDTO;
import com.example.ratelimiter.web.dto.global.UpdateRateLimiterRequestDTO;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimiterServiceWeb {

    private final RuntimeRateLimiterConfig runtimeConfig;

    public RateLimiterConfigResponseDTO getCurrentConfig() {
        var snapshot = runtimeConfig.snapshot();
        log.debug("Fetching current rate limiter config: {}", snapshot);
        return new RateLimiterConfigResponseDTO(
                snapshot.capacity(),
                snapshot.refillRatePerMiliSecond(),
                snapshot.windowSeconds(),
                snapshot.maxRequests(),
                snapshot.algorithm(),
                snapshot.enabled()
        );
    }

    public RateLimiterConfigResponseDTO updateConfig(UpdateRateLimiterRequestDTO request) {
        log.debug("Updating rate limiter config with PUT request: {}", request);
        var snapshot = new RateLimiterConfigSnapshot(
                request.getCapacity(),
                request.getRefillRatePerSecond(),
                request.getWindowSeconds(),
                request.getMaxRequests(),
                request.getAlgorithm(),
                request.isEnabled(),
                request.isFailOpen()
        );
        runtimeConfig.update(snapshot);
        log.debug("Rate limiter config updated successfully: {}", snapshot);
        return getCurrentConfig();
    }

    public RateLimiterConfigResponseDTO patchConfig(PatchRateLimiterRequestDTO request) {
        log.debug("Patching rate limiter config with PATCH request: {}", request);
        var currentSnapshot = runtimeConfig.snapshot();
        var updatedSnapshot = new RateLimiterConfigSnapshot(
                request.getCapacity() != null ? request.getCapacity() : currentSnapshot.capacity(),
                request.getRefillRatePerSecond() != null ? request.getRefillRatePerSecond() : currentSnapshot.refillRatePerMiliSecond(),
                request.getWindowSeconds() != null ? request.getWindowSeconds() : currentSnapshot.windowSeconds(),
                request.getMaxRequests() != null ? request.getMaxRequests() : currentSnapshot.maxRequests(),
                request.getAlgorithm() != null ? request.getAlgorithm() : currentSnapshot.algorithm(),
                request.getEnabled() != null ? request.getEnabled() : currentSnapshot.enabled(),
                request.getFailOpen() != null ? request.getFailOpen() : currentSnapshot.failOpen()
        );
        runtimeConfig.update(updatedSnapshot);
        log.debug("Rate limiter config patched successfully: {}", updatedSnapshot);
        return getCurrentConfig();
    }
}