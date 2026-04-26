package com.example.chronoping.service;

import com.example.chronoping.dto.request.CreateNotificationRequest;
import com.example.chronoping.dto.request.RescheduleNotificationRequest;
import com.example.chronoping.dto.request.UpdateNotificationRequest;
import com.example.chronoping.dto.response.NotificationResponse;
import com.example.chronoping.enums.NotificationChannel;
import com.example.chronoping.enums.NotificationStatus;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificationService {

    NotificationResponse createNotification(CreateNotificationRequest request);

    NotificationResponse getNotificationById(UUID id);

    Page<NotificationResponse> getNotifications(
            NotificationStatus status,
            NotificationChannel channel,
            String recipient,
            Pageable pageable);

    NotificationResponse updateNotification(UUID id, UpdateNotificationRequest request);

    NotificationResponse cancelNotification(UUID id);

    void deleteNotification(UUID id);

    NotificationResponse rescheduleNotification(UUID id, RescheduleNotificationRequest request);
}
