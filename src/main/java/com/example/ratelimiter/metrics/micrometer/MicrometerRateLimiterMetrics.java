package com.example.ratelimiter.metrics.micrometer;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import com.example.ratelimiter.metrics.RateLimiterMetrics;
import com.example.ratelimiter.metrics.vocabulary.RateLimitErrorType;
import com.example.ratelimiter.metrics.vocabulary.RateLimitStatus;

import static com.example.ratelimiter.metrics.vocabulary.MetricNames.DECISIONS;
import static com.example.ratelimiter.metrics.vocabulary.MetricNames.ERRORS;
import static com.example.ratelimiter.metrics.vocabulary.MetricNames.IN_MEMORY_LATENCY;
import static com.example.ratelimiter.metrics.vocabulary.MetricNames.REDIS_LATENCY;

import static com.example.ratelimiter.metrics.vocabulary.MetricTags.ALGORITHM;
import static com.example.ratelimiter.metrics.vocabulary.MetricTags.ERROR_TYPE;
import static com.example.ratelimiter.metrics.vocabulary.MetricTags.RESULT;
import static com.example.ratelimiter.metrics.vocabulary.MetricTags.RULE;

public class MicrometerRateLimiterMetrics implements RateLimiterMetrics {

    private final MeterRegistry registry;
    private final ConcurrentHashMap<String, Timer> redisLatencyTimers = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Timer> inMemoryLatencyTimers = new ConcurrentHashMap<>();

    public MicrometerRateLimiterMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    @Override
    public void recordDecision(String ruleName, String algorithm, RateLimitStatus result) {
        registry.counter(
                DECISIONS,
                RULE, ruleName,
                ALGORITHM, algorithm,
                RESULT, result.name()
        ).increment();
    }

    @Override
    public void recordRedisLatency(String algorithm, long durationMillis) {
        Timer timer = redisLatencyTimers.computeIfAbsent(
                algorithm,
                algo -> Timer.builder(REDIS_LATENCY)
                        .tag(ALGORITHM, algo)
                        .publishPercentileHistogram()
                        .register(registry)
        );
        timer.record(durationMillis, TimeUnit.MILLISECONDS);
    }

    @Override
    public void recordInMemoryLatency(String algorithm, long durationMillis) {
        Timer timer = inMemoryLatencyTimers.computeIfAbsent(
                algorithm,
                algo -> Timer.builder(IN_MEMORY_LATENCY)
                            .tag(ALGORITHM, algo)
                            .publishPercentileHistogram()
                            .register(registry)
        );
        timer.record(durationMillis, TimeUnit.MILLISECONDS);
    }


    @Override
    public void recordError(String ruleName, String algorithm, RateLimitErrorType errorType) {
        registry.counter(
                ERRORS,
                RULE, ruleName,
                ALGORITHM, algorithm,
                ERROR_TYPE, errorType.name()
        ).increment();
    }
}