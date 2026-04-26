package com.example.chronoping.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    @Valid
    private Scheduler scheduler = new Scheduler();

    @Valid
    private Notification notification = new Notification();

    @Getter
    @Setter
    public static class Scheduler {

        private boolean enabled = true;

        @Min(1000)
        private long fixedDelayMs = 30_000;

        @Min(1)
        private int batchSize = 50;
    }

    @Getter
    @Setter
    public static class Notification {

        @Min(0)
        private int defaultMaxRetries = 3;
    }
}
