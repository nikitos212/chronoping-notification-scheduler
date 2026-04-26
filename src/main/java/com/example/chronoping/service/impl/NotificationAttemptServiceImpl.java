package com.example.chronoping.service.impl;

import com.example.chronoping.dto.response.NotificationAttemptResponse;
import com.example.chronoping.entity.Notification;
import com.example.chronoping.entity.NotificationAttempt;
import com.example.chronoping.enums.AttemptStatus;
import com.example.chronoping.exception.NotificationNotFoundException;
import com.example.chronoping.mapper.NotificationAttemptMapper;
import com.example.chronoping.repository.NotificationAttemptRepository;
import com.example.chronoping.repository.NotificationRepository;
import com.example.chronoping.service.NotificationAttemptService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationAttemptServiceImpl implements NotificationAttemptService {

    private final NotificationAttemptRepository notificationAttemptRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationAttemptMapper notificationAttemptMapper;

    @Override
    @Transactional(readOnly = true)
    public List<NotificationAttemptResponse> getAttempts(UUID notificationId) {
        if (notificationRepository.findByIdAndDeletedAtIsNull(notificationId).isEmpty()) {
            throw new NotificationNotFoundException("Notification not found");
        }
        return notificationAttemptRepository.findByNotificationIdOrderByAttemptedAtDesc(notificationId).stream()
                .map(notificationAttemptMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public void recordAttempt(Notification notification, AttemptStatus status, String errorMessage, long durationMs) {
        NotificationAttempt attempt = NotificationAttempt.builder()
                .notification(notification)
                .status(status)
                .errorMessage(errorMessage)
                .durationMs(durationMs)
                .build();
        notificationAttemptRepository.save(attempt);
    }
}
