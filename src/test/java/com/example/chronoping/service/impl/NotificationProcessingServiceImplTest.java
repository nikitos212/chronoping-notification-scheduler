package com.example.chronoping.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.example.chronoping.config.AppProperties;
import com.example.chronoping.entity.Notification;
import com.example.chronoping.enums.NotificationChannel;
import com.example.chronoping.enums.NotificationStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationProcessingServiceImplTest {

    @Mock
    private NotificationProcessingTxService txService;

    private NotificationProcessingServiceImpl service;

    @BeforeEach
    void setUp() {
        AppProperties appProperties = new AppProperties();
        appProperties.getScheduler().setBatchSize(50);
        service = new NotificationProcessingServiceImpl(txService, appProperties);
    }

    @Test
    void processDueNotifications_returnsSummary() {
        Notification first = notification(UUID.randomUUID());
        Notification second = notification(UUID.randomUUID());
        Notification third = notification(UUID.randomUUID());

        when(txService.claimDueNotifications(50)).thenReturn(List.of(first, second, third));
        when(txService.processClaimedNotification(first.getId())).thenReturn(ProcessingOutcome.SENT);
        when(txService.processClaimedNotification(second.getId())).thenReturn(ProcessingOutcome.FAILED);
        when(txService.processClaimedNotification(third.getId())).thenReturn(ProcessingOutcome.RESCHEDULED);

        var result = service.processDueNotifications();

        assertThat(result.getProcessed()).isEqualTo(3);
        assertThat(result.getSent()).isEqualTo(1);
        assertThat(result.getFailed()).isEqualTo(1);
        assertThat(result.getRescheduled()).isEqualTo(1);
    }

    private Notification notification(UUID id) {
        return Notification.builder()
                .id(id)
                .recipient("user@example.com")
                .channel(NotificationChannel.EMAIL)
                .message("msg")
                .status(NotificationStatus.PROCESSING)
                .scheduledAt(LocalDateTime.now().minusMinutes(2))
                .retryCount(0)
                .maxRetries(3)
                .build();
    }
}
