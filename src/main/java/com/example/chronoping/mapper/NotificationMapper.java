package com.example.chronoping.mapper;

import com.example.chronoping.dto.request.CreateNotificationRequest;
import com.example.chronoping.dto.request.UpdateNotificationRequest;
import com.example.chronoping.dto.response.NotificationResponse;
import com.example.chronoping.entity.Notification;
import com.example.chronoping.enums.NotificationStatus;
import org.springframework.stereotype.Component;

@Component
public class NotificationMapper {

    public Notification toEntity(CreateNotificationRequest request, int defaultMaxRetries) {
        int maxRetries = request.getMaxRetries() != null ? request.getMaxRetries() : defaultMaxRetries;
        return Notification.builder()
                .recipient(request.getRecipient())
                .channel(request.getChannel())
                .subject(request.getSubject())
                .message(request.getMessage())
                .scheduledAt(request.getScheduledAt())
                .nextAttemptAt(request.getScheduledAt())
                .status(NotificationStatus.SCHEDULED)
                .retryCount(0)
                .maxRetries(maxRetries)
                .build();
    }

    public void updateEntity(Notification notification, UpdateNotificationRequest request) {
        if (request.getRecipient() != null) {
            notification.setRecipient(request.getRecipient());
        }
        if (request.getChannel() != null) {
            notification.setChannel(request.getChannel());
        }
        if (request.getSubject() != null) {
            notification.setSubject(request.getSubject());
        }
        if (request.getMessage() != null) {
            notification.setMessage(request.getMessage());
        }
        if (request.getScheduledAt() != null) {
            notification.setScheduledAt(request.getScheduledAt());
            notification.setNextAttemptAt(request.getScheduledAt());
        }
        if (request.getMaxRetries() != null) {
            notification.setMaxRetries(request.getMaxRetries());
        }
        notification.setStatus(NotificationStatus.SCHEDULED);
    }

    public NotificationResponse toResponse(Notification notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .recipient(notification.getRecipient())
                .channel(notification.getChannel())
                .subject(notification.getSubject())
                .message(notification.getMessage())
                .scheduledAt(notification.getScheduledAt())
                .nextAttemptAt(notification.getNextAttemptAt())
                .status(notification.getStatus())
                .retryCount(notification.getRetryCount())
                .maxRetries(notification.getMaxRetries())
                .lastError(notification.getLastError())
                .sentAt(notification.getSentAt())
                .failedAt(notification.getFailedAt())
                .cancelledAt(notification.getCancelledAt())
                .createdAt(notification.getCreatedAt())
                .updatedAt(notification.getUpdatedAt())
                .build();
    }
}
