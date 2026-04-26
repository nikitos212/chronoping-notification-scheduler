package com.example.chronoping.service.impl;

import com.example.chronoping.dto.response.NotificationStatsResponse;
import com.example.chronoping.enums.NotificationStatus;
import com.example.chronoping.repository.NotificationRepository;
import com.example.chronoping.repository.NotificationStatusCountProjection;
import com.example.chronoping.service.NotificationStatsService;
import java.util.EnumMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationStatsServiceImpl implements NotificationStatsService {

    private final NotificationRepository notificationRepository;

    @Override
    @Transactional(readOnly = true)
    public NotificationStatsResponse getStats() {
        long total = notificationRepository.countActive();

        Map<NotificationStatus, Long> counters = new EnumMap<>(NotificationStatus.class);
        for (NotificationStatus status : NotificationStatus.values()) {
            counters.put(status, 0L);
        }

        for (NotificationStatusCountProjection item : notificationRepository.countByStatus()) {
            counters.put(item.getStatus(), item.getCount());
        }

        return NotificationStatsResponse.builder()
                .total(total)
                .scheduled(counters.get(NotificationStatus.SCHEDULED))
                .processing(counters.get(NotificationStatus.PROCESSING))
                .sent(counters.get(NotificationStatus.SENT))
                .failed(counters.get(NotificationStatus.FAILED))
                .cancelled(counters.get(NotificationStatus.CANCELLED))
                .build();
    }
}
