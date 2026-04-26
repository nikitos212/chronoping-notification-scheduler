package com.example.chronoping.service.impl;

import com.example.chronoping.config.AppProperties;
import com.example.chronoping.dto.request.CreateNotificationRequest;
import com.example.chronoping.dto.request.RescheduleNotificationRequest;
import com.example.chronoping.dto.request.UpdateNotificationRequest;
import com.example.chronoping.dto.response.NotificationResponse;
import com.example.chronoping.entity.Notification;
import com.example.chronoping.enums.NotificationChannel;
import com.example.chronoping.enums.NotificationStatus;
import com.example.chronoping.exception.InvalidNotificationStateException;
import com.example.chronoping.exception.NotificationNotFoundException;
import com.example.chronoping.mapper.NotificationMapper;
import com.example.chronoping.repository.NotificationRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements com.example.chronoping.service.NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;
    private final AppProperties appProperties;

    @Override
    @Transactional
    public NotificationResponse createNotification(CreateNotificationRequest request) {
        if (!request.getScheduledAt().isAfter(LocalDateTime.now())) {
            throw new InvalidNotificationStateException("scheduledAt must be in the future");
        }
        Notification notification = notificationMapper.toEntity(
                request,
                appProperties.getNotification().getDefaultMaxRetries());
        Notification saved = notificationRepository.save(notification);
        return notificationMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationResponse getNotificationById(UUID id) {
        return notificationRepository
                .findByIdAndDeletedAtIsNull(id)
                .map(notificationMapper::toResponse)
                .orElseThrow(() -> new NotificationNotFoundException("Notification not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> getNotifications(
            NotificationStatus status,
            NotificationChannel channel,
            String recipient,
            Pageable pageable) {

        Specification<Notification> specification = (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(criteriaBuilder.isNull(root.get("deletedAt")));

            if (status != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), status));
            }
            if (channel != null) {
                predicates.add(criteriaBuilder.equal(root.get("channel"), channel));
            }
            if (recipient != null && !recipient.isBlank()) {
                predicates.add(criteriaBuilder.equal(root.get("recipient"), recipient));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };

        return notificationRepository.findAll(specification, pageable).map(notificationMapper::toResponse);
    }

    @Override
    @Transactional
    public NotificationResponse updateNotification(UUID id, UpdateNotificationRequest request) {
        Notification notification = getActiveById(id);

        if (notification.getStatus() != NotificationStatus.SCHEDULED) {
            throw new InvalidNotificationStateException("Only SCHEDULED notifications can be updated");
        }

        if (request.getScheduledAt() != null && !request.getScheduledAt().isAfter(LocalDateTime.now())) {
            throw new InvalidNotificationStateException("scheduledAt must be in the future");
        }

        notificationMapper.updateEntity(notification, request);
        return notificationMapper.toResponse(notification);
    }

    @Override
    @Transactional
    public NotificationResponse cancelNotification(UUID id) {
        Notification notification = getActiveById(id);

        if (notification.getStatus() != NotificationStatus.SCHEDULED) {
            throw new InvalidNotificationStateException("Only SCHEDULED notifications can be cancelled");
        }

        notification.setStatus(NotificationStatus.CANCELLED);
        notification.setCancelledAt(LocalDateTime.now());
        notification.setNextAttemptAt(null);

        return notificationMapper.toResponse(notification);
    }

    @Override
    @Transactional
    public void deleteNotification(UUID id) {
        Notification notification = getActiveById(id);
        notification.setDeletedAt(LocalDateTime.now());
    }

    @Override
    @Transactional
    public NotificationResponse rescheduleNotification(UUID id, RescheduleNotificationRequest request) {
        Notification notification = getActiveById(id);

        if (notification.getStatus() != NotificationStatus.FAILED
                && notification.getStatus() != NotificationStatus.CANCELLED) {
            throw new InvalidNotificationStateException("Only FAILED or CANCELLED notifications can be rescheduled");
        }

        if (!request.getScheduledAt().isAfter(LocalDateTime.now())) {
            throw new InvalidNotificationStateException("scheduledAt must be in the future");
        }

        notification.setStatus(NotificationStatus.SCHEDULED);
        notification.setScheduledAt(request.getScheduledAt());
        notification.setNextAttemptAt(request.getScheduledAt());
        notification.setRetryCount(0);
        notification.setLastError(null);
        notification.setFailedAt(null);
        notification.setCancelledAt(null);
        notification.setSentAt(null);

        return notificationMapper.toResponse(notification);
    }

    private Notification getActiveById(UUID id) {
        return notificationRepository
                .findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new NotificationNotFoundException("Notification not found"));
    }
}
