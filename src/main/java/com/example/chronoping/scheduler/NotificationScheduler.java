package com.example.chronoping.scheduler;

import com.example.chronoping.dto.response.ProcessDueSummaryResponse;
import com.example.chronoping.service.NotificationProcessingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.scheduler", name = "enabled", havingValue = "true", matchIfMissing = true)
public class NotificationScheduler {

    private final NotificationProcessingService notificationProcessingService;

    @Scheduled(fixedDelayString = "${app.scheduler.fixed-delay-ms:30000}")
    public void processDueNotifications() {
        ProcessDueSummaryResponse summary = notificationProcessingService.processDueNotifications();
        if (summary.getProcessed() > 0) {
            log.info(
                    "Scheduler processed notifications: processed={}, sent={}, failed={}, rescheduled={}",
                    summary.getProcessed(),
                    summary.getSent(),
                    summary.getFailed(),
                    summary.getRescheduled());
        }
    }
}
