package com.example.ratelimiter.metrics.vocabulary;

public final class MetricTagValues {

    private MetricTagValues() {}

    public static String algorithm(String algorithm) {
        return algorithm.toLowerCase();
    }
}

