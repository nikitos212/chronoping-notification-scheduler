package com.example.chronoping.repository;

import com.example.chronoping.entity.Notification;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, UUID>, JpaSpecificationExecutor<Notification> {

    Optional<Notification> findByIdAndDeletedAtIsNull(UUID id);

    List<Notification> findAllByIdInAndDeletedAtIsNull(List<UUID> ids);

    @Query(
            value = """
                    SELECT id
                    FROM notifications
                    WHERE deleted_at IS NULL
                      AND status = 'SCHEDULED'
                      AND scheduled_at <= :now
                      AND (next_attempt_at IS NULL OR next_attempt_at <= :now)
                    ORDER BY scheduled_at ASC
                    LIMIT :limit
                    FOR UPDATE SKIP LOCKED
                    """,
            nativeQuery = true)
    List<UUID> lockDueNotificationIds(@Param("now") LocalDateTime now, @Param("limit") int limit);

    @Query("""
            SELECT n.status AS status, COUNT(n) AS count
            FROM Notification n
            WHERE n.deletedAt IS NULL
            GROUP BY n.status
            """)
    List<NotificationStatusCountProjection> countByStatus();

    @Query("SELECT COUNT(n) FROM Notification n WHERE n.deletedAt IS NULL")
    long countActive();
}
