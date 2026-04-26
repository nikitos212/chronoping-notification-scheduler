package com.example.chronoping.util;

import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

@Component
public class RetryPolicy {

    public LocalDateTime calculateNextAttemptAt(int retryCount, LocalDateTime from) {
        return from.plusMinutes(resolveBackoffMinutes(retryCount));
    }

    long resolveBackoffMinutes(int retryCount) {
        if (retryCount <= 1) {
            return 1;
        }
        if (retryCount == 2) {
            return 5;
        }
        if (retryCount == 3) {
            return 15;
        }
        return 30;
    }
}
