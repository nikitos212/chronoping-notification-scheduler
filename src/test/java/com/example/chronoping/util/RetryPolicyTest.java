package com.example.chronoping.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class RetryPolicyTest {

    private final RetryPolicy retryPolicy = new RetryPolicy();

    @Test
    void calculateNextAttemptAt_firstRetryOneMinute() {
        LocalDateTime now = LocalDateTime.of(2027, 1, 1, 10, 0);
        assertThat(retryPolicy.calculateNextAttemptAt(1, now)).isEqualTo(now.plusMinutes(1));
    }

    @Test
    void calculateNextAttemptAt_secondRetryFiveMinutes() {
        LocalDateTime now = LocalDateTime.of(2027, 1, 1, 10, 0);
        assertThat(retryPolicy.calculateNextAttemptAt(2, now)).isEqualTo(now.plusMinutes(5));
    }

    @Test
    void calculateNextAttemptAt_thirdRetryFifteenMinutes() {
        LocalDateTime now = LocalDateTime.of(2027, 1, 1, 10, 0);
        assertThat(retryPolicy.calculateNextAttemptAt(3, now)).isEqualTo(now.plusMinutes(15));
    }

    @Test
    void calculateNextAttemptAt_moreThanThirdRetryThirtyMinutes() {
        LocalDateTime now = LocalDateTime.of(2027, 1, 1, 10, 0);
        assertThat(retryPolicy.calculateNextAttemptAt(4, now)).isEqualTo(now.plusMinutes(30));
    }
}
