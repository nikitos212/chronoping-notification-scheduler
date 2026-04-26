package com.example.chronoping.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.chronoping.entity.Notification;
import com.example.chronoping.enums.NotificationChannel;
import com.example.chronoping.enums.NotificationStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@DataJpaTest
@Testcontainers(disabledWithoutDocker = true)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class NotificationRepositoryIntegrationTest {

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
    }

    @Autowired
    private NotificationRepository notificationRepository;

    @Test
    void lockDueNotificationIds_returnsOnlyDueNotifications() {
        Notification due = notificationRepository.save(notification(
                LocalDateTime.now().minusMinutes(2),
                LocalDateTime.now().minusMinutes(1),
                NotificationStatus.SCHEDULED,
                null));

        notificationRepository.save(notification(
                LocalDateTime.now().plusMinutes(10),
                LocalDateTime.now().plusMinutes(10),
                NotificationStatus.SCHEDULED,
                null));

        notificationRepository.save(notification(
                LocalDateTime.now().minusMinutes(10),
                LocalDateTime.now().plusMinutes(5),
                NotificationStatus.SCHEDULED,
                null));

        notificationRepository.save(notification(
                LocalDateTime.now().minusMinutes(3),
                LocalDateTime.now().minusMinutes(3),
                NotificationStatus.SENT,
                null));

        notificationRepository.save(notification(
                LocalDateTime.now().minusMinutes(3),
                LocalDateTime.now().minusMinutes(3),
                NotificationStatus.SCHEDULED,
                LocalDateTime.now()));

        List<UUID> ids = notificationRepository.lockDueNotificationIds(LocalDateTime.now(), 50);

        assertThat(ids).containsExactly(due.getId());
    }

    private Notification notification(
            LocalDateTime scheduledAt,
            LocalDateTime nextAttemptAt,
            NotificationStatus status,
            LocalDateTime deletedAt) {

        return Notification.builder()
                .id(UUID.randomUUID())
                .recipient("user@example.com")
                .channel(NotificationChannel.EMAIL)
                .subject("Subject")
                .message("Message")
                .status(status)
                .scheduledAt(scheduledAt)
                .nextAttemptAt(nextAttemptAt)
                .retryCount(0)
                .maxRetries(3)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .deletedAt(deletedAt)
                .build();
    }
}
