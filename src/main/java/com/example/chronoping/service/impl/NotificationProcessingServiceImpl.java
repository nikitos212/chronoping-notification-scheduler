package com.example.chronoping.service.impl;

import com.example.chronoping.config.AppProperties;
import com.example.chronoping.dto.response.ProcessDueSummaryResponse;
import com.example.chronoping.entity.Notification;
import com.example.chronoping.service.NotificationProcessingService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationProcessingServiceImpl implements NotificationProcessingService {

    private final NotificationProcessingTxService txService;
    private final AppProperties appProperties;

    @Override
    public ProcessDueSummaryResponse processDueNotifications() {
        int batchSize = appProperties.getScheduler().getBatchSize();
        List<Notification> claimedNotifications = txService.claimDueNotifications(batchSize);

        int sent = 0;
        int failed = 0;
        int rescheduled = 0;

        for (Notification claimed : claimedNotifications) {
            ProcessingOutcome outcome = txService.processClaimedNotification(claimed.getId());
            if (outcome == ProcessingOutcome.SENT) {
                sent++;
            } else if (outcome == ProcessingOutcome.FAILED) {
                failed++;
            } else if (outcome == ProcessingOutcome.RESCHEDULED) {
                rescheduled++;
            }
        }

        return ProcessDueSummaryResponse.builder()
                .processed(claimedNotifications.size())
                .sent(sent)
                .failed(failed)
                .rescheduled(rescheduled)
                .build();
    }
}
