package com.example.chronoping.dto.response;

import com.example.chronoping.enums.NotificationChannel;
import com.example.chronoping.enums.NotificationStatus;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class NotificationResponse {
    UUID id;
    String recipient;
    NotificationChannel channel;
    String subject;
    String message;
    LocalDateTime scheduledAt;
    LocalDateTime nextAttemptAt;
    NotificationStatus status;
    Integer retryCount;
    Integer maxRetries;
    String lastError;
    LocalDateTime sentAt;
    LocalDateTime failedAt;
    LocalDateTime cancelledAt;
    LocalDateTime createdAt;
    LocalDateTime updatedAt;
}
