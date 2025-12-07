package com.example.ratelimiter.web.controller;

import com.example.ratelimiter.core.RateLimiter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RateLimiterController {

    private final RateLimiter rateLimiter;

    @Autowired
    public RateLimiterController(RateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    @GetMapping("/check")
    public ResponseEntity<String> checkRateLimit(@RequestParam String key) {
        if (rateLimiter.isAllowed(key)) {
            return ResponseEntity.ok("Allowed");
        } else {
            return ResponseEntity.status(429).body("Rate limit exceeded");  // 429 Too Many Requests
        }
    }
}