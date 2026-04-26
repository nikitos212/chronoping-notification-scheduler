package com.example.chronoping.dto.response;

import com.example.chronoping.enums.AttemptStatus;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class NotificationAttemptResponse {
    UUID id;
    UUID notificationId;
    LocalDateTime attemptedAt;
    AttemptStatus status;
    String errorMessage;
    Long durationMs;
}
