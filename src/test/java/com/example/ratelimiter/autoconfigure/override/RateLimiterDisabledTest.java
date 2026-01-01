package com.example.ratelimiter.autoconfigure.override;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.example.ratelimiter.autoconfigure.RateLimiterAutoConfiguration;
import com.example.ratelimiter.core.RateLimiter;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimiterDisabledTest {

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner()
                    .withConfiguration(
                            AutoConfigurations.of(RateLimiterAutoConfiguration.class)
                    );

    @Test
    void noRateLimiterBeansCreatedWhenDisabled() {
        contextRunner
                .withPropertyValues("rate.limiter.enabled=false")
                .run(context -> {
                    assertThat(context).doesNotHaveBean(RateLimiter.class);
                });
    }
}
