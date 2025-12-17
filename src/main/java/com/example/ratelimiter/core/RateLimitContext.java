package com.example.ratelimiter.core;

import jakarta.servlet.http.HttpServletRequest;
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

    /**
     * Build RateLimitContext from HttpServletRequest.
     * Extracts IP, principal, path, method, and optionally userId from headers/session.
     */
    public static RateLimitContext from(HttpServletRequest request) {
        String ip = extractClientIp(request);
        String principal = request.getUserPrincipal() != null
                ? request.getUserPrincipal().getName()
                : "anonymous";
        // Optional: extract userId from headers or session
        String userId = request.getHeader("user_id");
        String path = request.getRequestURI();
        String method = request.getMethod();

        return new RateLimitContext(principal, ip, userId, path, method);
    }

    /**
     * Extracts the real client IP considering reverse proxies.
     */
    private static String extractClientIp(HttpServletRequest request) {
        // "X-Forwarded-For" contains the real IP of the user instead of the IP of the proxy
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isEmpty()) {
            // In case of multiple IPs, take the first one
            return ip.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
