package com.example.ratelimiter.autoconfigure.metrics;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.FilteredClassLoader;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import com.example.ratelimiter.metrics.RateLimiterMetrics;

import static org.assertj.core.api.Assertions.assertThat;

class MetricsAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner()
                    .withConfiguration(
                            AutoConfigurations.of(MicrometerRateLimiterMetricsAutoConfiguration.class)
                    );

    @Test
    void metricsBeanCreatedWhenMeterRegistryPresent() {
        // Provide a simple MeterRegistry bean so the auto-config creates RateLimiterMetrics
        contextRunner
                .withBean(SimpleMeterRegistry.class)
                .run(context -> {
                    assertThat(context).hasSingleBean(RateLimiterMetrics.class);
                    assertThat(context).hasSingleBean(MeterRegistry.class);
                });
    }

    @Test
    void metricsBeanNotCreatedWhenNoRegistryPresent() {
        // Simulate absence of MeterRegistry by filtering it from the classpath
        contextRunner
                .withClassLoader(new FilteredClassLoader(MeterRegistry.class))
                .run(context -> {
                    assertThat(context).doesNotHaveBean(RateLimiterMetrics.class);
                });
    }
}
