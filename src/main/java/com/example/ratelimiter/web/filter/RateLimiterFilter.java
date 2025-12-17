package com.example.ratelimiter.web.filter;

import com.example.ratelimiter.core.RateLimitContext;
import com.example.ratelimiter.core.service.RateLimiterService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Objects;

@Component
@RequiredArgsConstructor
public class RateLimiterFilter extends OncePerRequestFilter {

    private final RateLimiterService rateLimiterService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain chain
    ) throws IOException, ServletException {

        RateLimitContext ctx = Objects.requireNonNull(RateLimitContext.from(request));

        boolean allowed = rateLimiterService.allow(ctx);

        if (!allowed) {
            response.setStatus(4229);
            response.getWriter().write("Too Many Requests");
            return;
        }

        chain.doFilter(request, response);
    }
}