package com.example.chronoping.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;

import com.example.chronoping.dto.response.ProcessDueSummaryResponse;
import com.example.chronoping.entity.Notification;
import com.example.chronoping.enums.AttemptStatus;
import com.example.chronoping.enums.NotificationChannel;
import com.example.chronoping.enums.NotificationStatus;
import com.example.chronoping.repository.NotificationAttemptRepository;
import com.example.chronoping.repository.NotificationRepository;
import com.example.chronoping.service.NotificationProcessingService;
import com.example.chronoping.service.sender.NotificationSender;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {"app.scheduler.enabled=false"})
class NotificationProcessingServiceIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16")
            .withDatabaseName("chronoping_db")
            .withUsername("chronoping")
            .withPassword("chronoping");

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.flyway.enabled", () -> true);
        registry.add("app.scheduler.batch-size", () -> 50);
    }

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private NotificationAttemptRepository notificationAttemptRepository;

    @Autowired
    private NotificationProcessingService notificationProcessingService;

    @MockitoBean
    private NotificationSender notificationSender;

    @BeforeEach
    void setUp() {
        notificationAttemptRepository.deleteAll();
        notificationRepository.deleteAll();
    }

    @Test
    void processDueNotifications_successfulFlow() {
        Notification due = Notification.builder()
                .id(UUID.randomUUID())
                .recipient("user@example.com")
                .channel(NotificationChannel.EMAIL)
                .subject("Reminder")
                .message("Team sync")
                .status(NotificationStatus.SCHEDULED)
                .scheduledAt(LocalDateTime.now().minusMinutes(1))
                .nextAttemptAt(LocalDateTime.now().minusMinutes(1))
                .retryCount(0)
                .maxRetries(3)
                .createdAt(LocalDateTime.now())
                .build();

        notificationRepository.save(due);
        doNothing().when(notificationSender).send(any(Notification.class));

        ProcessDueSummaryResponse summary = notificationProcessingService.processDueNotifications();

        Notification updated = notificationRepository.findByIdAndDeletedAtIsNull(due.getId()).orElseThrow();

        assertThat(summary.getProcessed()).isEqualTo(1);
        assertThat(summary.getSent()).isEqualTo(1);
        assertThat(summary.getFailed()).isZero();
        assertThat(summary.getRescheduled()).isZero();

        assertThat(updated.getStatus()).isEqualTo(NotificationStatus.SENT);
        assertThat(updated.getSentAt()).isNotNull();

        var attempts = notificationAttemptRepository.findByNotificationIdOrderByAttemptedAtDesc(due.getId());
        assertThat(attempts).hasSize(1);
        assertThat(attempts.get(0).getStatus()).isEqualTo(AttemptStatus.SUCCESS);
    }
}
