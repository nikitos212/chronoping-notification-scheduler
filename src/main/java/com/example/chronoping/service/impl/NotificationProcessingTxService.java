package com.example.chronoping.service.impl;

import com.example.chronoping.entity.Notification;
import com.example.chronoping.enums.AttemptStatus;
import com.example.chronoping.enums.NotificationStatus;
import com.example.chronoping.repository.NotificationRepository;
import com.example.chronoping.service.NotificationAttemptService;
import com.example.chronoping.service.sender.NotificationSender;
import com.example.chronoping.util.RetryPolicy;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationProcessingTxService {

    private final NotificationRepository notificationRepository;
    private final NotificationSender notificationSender;
    private final NotificationAttemptService notificationAttemptService;
    private final RetryPolicy retryPolicy;

    @Transactional
    public List<Notification> claimDueNotifications(int batchSize) {
        LocalDateTime now = LocalDateTime.now();
        List<UUID> ids = notificationRepository.lockDueNotificationIds(now, batchSize);

        if (ids.isEmpty()) {
            return List.of();
        }

        List<Notification> found = notificationRepository.findAllByIdInAndDeletedAtIsNull(ids);
        Map<UUID, Notification> byId = new HashMap<>();
        for (Notification notification : found) {
            byId.put(notification.getId(), notification);
        }

        List<Notification> ordered = ids.stream().map(byId::get).filter(item -> item != null).toList();
        for (Notification notification : ordered) {
            notification.setStatus(NotificationStatus.PROCESSING);
        }

        notificationRepository.saveAll(ordered);
        return ordered;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ProcessingOutcome processClaimedNotification(UUID notificationId) {
        Notification notification = notificationRepository
                .findByIdAndDeletedAtIsNull(notificationId)
                .orElse(null);

        if (notification == null || notification.getStatus() != NotificationStatus.PROCESSING) {
            return ProcessingOutcome.SKIPPED;
        }

        LocalDateTime now = LocalDateTime.now();
        long startedAt = System.nanoTime();

        try {
            notificationSender.send(notification);

            notification.setStatus(NotificationStatus.SENT);
            notification.setSentAt(now);
            notification.setFailedAt(null);
            notification.setLastError(null);
            notification.setNextAttemptAt(null);

            long durationMs = Duration.ofNanos(System.nanoTime() - startedAt).toMillis();
            notificationAttemptService.recordAttempt(notification, AttemptStatus.SUCCESS, null, durationMs);
            return ProcessingOutcome.SENT;
        } catch (Exception ex) {
            int retryCount = notification.getRetryCount() + 1;
            notification.setRetryCount(retryCount);

            String error = extractError(ex);
            notification.setLastError(error);

            long durationMs = Duration.ofNanos(System.nanoTime() - startedAt).toMillis();
            notificationAttemptService.recordAttempt(notification, AttemptStatus.FAILED, error, durationMs);

            if (retryCount < notification.getMaxRetries()) {
                notification.setStatus(NotificationStatus.SCHEDULED);
                notification.setNextAttemptAt(retryPolicy.calculateNextAttemptAt(retryCount, now));
                log.warn(
                        "Notification {} failed, rescheduled for retry #{}",
                        notification.getId(),
                        retryCount);
                return ProcessingOutcome.RESCHEDULED;
            }

            notification.setStatus(NotificationStatus.FAILED);
            notification.setFailedAt(now);
            notification.setNextAttemptAt(null);
            log.error("Notification {} failed and exhausted retries", notification.getId());
            return ProcessingOutcome.FAILED;
        }
    }

    private String extractError(Exception ex) {
        String message = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
        if (message.length() <= 500) {
            return message;
        }
        return message.substring(0, 500);
    }
}
