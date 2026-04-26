package com.example.chronoping.mapper;

import com.example.chronoping.dto.response.NotificationAttemptResponse;
import com.example.chronoping.entity.NotificationAttempt;
import org.springframework.stereotype.Component;

@Component
public class NotificationAttemptMapper {

    public NotificationAttemptResponse toResponse(NotificationAttempt attempt) {
        return NotificationAttemptResponse.builder()
                .id(attempt.getId())
                .notificationId(attempt.getNotification().getId())
                .attemptedAt(attempt.getAttemptedAt())
                .status(attempt.getStatus())
                .errorMessage(attempt.getErrorMessage())
                .durationMs(attempt.getDurationMs())
                .build();
    }
}
