package com.example.chronoping.service;

import com.example.chronoping.dto.response.NotificationAttemptResponse;
import com.example.chronoping.entity.Notification;
import com.example.chronoping.enums.AttemptStatus;
import java.util.List;
import java.util.UUID;

public interface NotificationAttemptService {

    List<NotificationAttemptResponse> getAttempts(UUID notificationId);

    void recordAttempt(Notification notification, AttemptStatus status, String errorMessage, long durationMs);
}
