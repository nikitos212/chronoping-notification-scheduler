package com.example.chronoping.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.chronoping.entity.Notification;
import com.example.chronoping.enums.AttemptStatus;
import com.example.chronoping.enums.NotificationChannel;
import com.example.chronoping.enums.NotificationStatus;
import com.example.chronoping.repository.NotificationRepository;
import com.example.chronoping.service.NotificationAttemptService;
import com.example.chronoping.service.sender.NotificationSender;
import com.example.chronoping.util.RetryPolicy;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationProcessingTxServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private NotificationSender notificationSender;

    @Mock
    private NotificationAttemptService notificationAttemptService;

    @Mock
    private RetryPolicy retryPolicy;

    private NotificationProcessingTxService service;

    @BeforeEach
    void setUp() {
        service = new NotificationProcessingTxService(
                notificationRepository,
                notificationSender,
                notificationAttemptService,
                retryPolicy);
    }

    @Test
    void processClaimedNotification_retryWhenSenderFails() {
        Notification notification = processingNotification(0, 3);
        when(notificationRepository.findByIdAndDeletedAtIsNull(notification.getId())).thenReturn(Optional.of(notification));
        when(retryPolicy.calculateNextAttemptAt(eq(1), any(LocalDateTime.class)))
                .thenReturn(LocalDateTime.now().plusMinutes(1));

        RuntimeException sendException = new RuntimeException("Temporary failure");
        org.mockito.Mockito.doThrow(sendException).when(notificationSender).send(notification);

        ProcessingOutcome outcome = service.processClaimedNotification(notification.getId());

        assertThat(outcome).isEqualTo(ProcessingOutcome.RESCHEDULED);
        assertThat(notification.getRetryCount()).isEqualTo(1);
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.SCHEDULED);
        assertThat(notification.getLastError()).contains("Temporary failure");
        assertThat(notification.getNextAttemptAt()).isNotNull();
        verify(notificationAttemptService).recordAttempt(eq(notification), eq(AttemptStatus.FAILED), any(), any(Long.class));
    }

    @Test
    void processClaimedNotification_marksFailedAfterMaxRetries() {
        Notification notification = processingNotification(2, 3);
        when(notificationRepository.findByIdAndDeletedAtIsNull(notification.getId())).thenReturn(Optional.of(notification));

        org.mockito.Mockito.doThrow(new RuntimeException("Permanent failure")).when(notificationSender).send(notification);

        ProcessingOutcome outcome = service.processClaimedNotification(notification.getId());

        assertThat(outcome).isEqualTo(ProcessingOutcome.FAILED);
        assertThat(notification.getRetryCount()).isEqualTo(3);
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(notification.getFailedAt()).isNotNull();
        verify(retryPolicy, never()).calculateNextAttemptAt(any(Integer.class), any(LocalDateTime.class));
    }

    @Test
    void processClaimedNotification_successfulSend() {
        Notification notification = processingNotification(0, 3);
        when(notificationRepository.findByIdAndDeletedAtIsNull(notification.getId())).thenReturn(Optional.of(notification));

        ProcessingOutcome outcome = service.processClaimedNotification(notification.getId());

        assertThat(outcome).isEqualTo(ProcessingOutcome.SENT);
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.SENT);
        assertThat(notification.getSentAt()).isNotNull();
        assertThat(notification.getNextAttemptAt()).isNull();
        verify(notificationAttemptService).recordAttempt(eq(notification), eq(AttemptStatus.SUCCESS), eq(null), any(Long.class));
    }

    private Notification processingNotification(int retryCount, int maxRetries) {
        return Notification.builder()
                .id(UUID.randomUUID())
                .recipient("user@example.com")
                .channel(NotificationChannel.EMAIL)
                .message("Message")
                .status(NotificationStatus.PROCESSING)
                .scheduledAt(LocalDateTime.now().minusMinutes(1))
                .nextAttemptAt(LocalDateTime.now().minusMinutes(1))
                .retryCount(retryCount)
                .maxRetries(maxRetries)
                .createdAt(LocalDateTime.now())
                .build();
    }
}
