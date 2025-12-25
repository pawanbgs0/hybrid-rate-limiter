package com.example.ratelimiter.core;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RateLimitContext {

    private final String principal;
    private final String ip;
    private final String userId;
    private final String path;
    private final String method;
}
