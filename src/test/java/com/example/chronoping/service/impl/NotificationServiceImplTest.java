package com.example.chronoping.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.chronoping.config.AppProperties;
import com.example.chronoping.dto.request.CreateNotificationRequest;
import com.example.chronoping.dto.request.UpdateNotificationRequest;
import com.example.chronoping.entity.Notification;
import com.example.chronoping.enums.NotificationChannel;
import com.example.chronoping.enums.NotificationStatus;
import com.example.chronoping.exception.InvalidNotificationStateException;
import com.example.chronoping.mapper.NotificationMapper;
import com.example.chronoping.repository.NotificationRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;

    private NotificationServiceImpl notificationService;

    @BeforeEach
    void setUp() {
        AppProperties appProperties = new AppProperties();
        appProperties.getNotification().setDefaultMaxRetries(3);
        notificationService = new NotificationServiceImpl(notificationRepository, new NotificationMapper(), appProperties);
    }

    @Test
    void createNotification_success() {
        CreateNotificationRequest request = new CreateNotificationRequest();
        request.setRecipient("user@example.com");
        request.setChannel(NotificationChannel.EMAIL);
        request.setSubject("Meeting reminder");
        request.setMessage("Team sync starts in 10 minutes");
        request.setScheduledAt(LocalDateTime.now().plusHours(1));

        when(notificationRepository.save(any(Notification.class))).thenAnswer(invocation -> {
            Notification notification = invocation.getArgument(0);
            notification.setId(UUID.randomUUID());
            notification.setCreatedAt(LocalDateTime.now());
            notification.setUpdatedAt(LocalDateTime.now());
            return notification;
        });

        var response = notificationService.createNotification(request);

        assertThat(response.getStatus()).isEqualTo(NotificationStatus.SCHEDULED);
        assertThat(response.getRetryCount()).isEqualTo(0);
        assertThat(response.getMaxRetries()).isEqualTo(3);
        assertThat(response.getNextAttemptAt()).isEqualTo(request.getScheduledAt());
    }

    @Test
    void createNotification_pastScheduledAt_throwsConflict() {
        CreateNotificationRequest request = new CreateNotificationRequest();
        request.setRecipient("user@example.com");
        request.setChannel(NotificationChannel.EMAIL);
        request.setMessage("message");
        request.setScheduledAt(LocalDateTime.now().minusMinutes(1));

        assertThatThrownBy(() -> notificationService.createNotification(request))
                .isInstanceOf(InvalidNotificationStateException.class)
                .hasMessageContaining("scheduledAt must be in the future");

        verify(notificationRepository, never()).save(any(Notification.class));
    }

    @Test
    void updateNotification_onlyScheduledAllowed() {
        UUID id = UUID.randomUUID();
        Notification existing = baseNotification(id, NotificationStatus.SCHEDULED);

        when(notificationRepository.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(existing));

        UpdateNotificationRequest request = new UpdateNotificationRequest();
        request.setMessage("updated");
        request.setScheduledAt(LocalDateTime.now().plusHours(2));

        var response = notificationService.updateNotification(id, request);

        assertThat(response.getMessage()).isEqualTo("updated");
        assertThat(response.getStatus()).isEqualTo(NotificationStatus.SCHEDULED);
        assertThat(response.getScheduledAt()).isEqualTo(request.getScheduledAt());
        assertThat(response.getNextAttemptAt()).isEqualTo(request.getScheduledAt());
    }

    @Test
    void updateNotification_sentNotification_throwsConflict() {
        UUID id = UUID.randomUUID();
        Notification existing = baseNotification(id, NotificationStatus.SENT);

        when(notificationRepository.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(existing));

        UpdateNotificationRequest request = new UpdateNotificationRequest();
        request.setMessage("updated");

        assertThatThrownBy(() -> notificationService.updateNotification(id, request))
                .isInstanceOf(InvalidNotificationStateException.class)
                .hasMessageContaining("Only SCHEDULED notifications can be updated");
    }

    @Test
    void cancelNotification_scheduled_success() {
        UUID id = UUID.randomUUID();
        Notification existing = baseNotification(id, NotificationStatus.SCHEDULED);

        when(notificationRepository.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(existing));

        var response = notificationService.cancelNotification(id);

        assertThat(response.getStatus()).isEqualTo(NotificationStatus.CANCELLED);
        assertThat(response.getCancelledAt()).isNotNull();
    }

    @Test
    void cancelNotification_sent_throwsConflict() {
        UUID id = UUID.randomUUID();
        Notification existing = baseNotification(id, NotificationStatus.SENT);

        when(notificationRepository.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> notificationService.cancelNotification(id))
                .isInstanceOf(InvalidNotificationStateException.class)
                .hasMessageContaining("Only SCHEDULED notifications can be cancelled");
    }

    private Notification baseNotification(UUID id, NotificationStatus status) {
        return Notification.builder()
                .id(id)
                .recipient("user@example.com")
                .channel(NotificationChannel.EMAIL)
                .subject("Subject")
                .message("Message")
                .status(status)
                .scheduledAt(LocalDateTime.now().plusHours(1))
                .nextAttemptAt(LocalDateTime.now().plusHours(1))
                .retryCount(0)
                .maxRetries(3)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }
}
