package com.example.chronoping.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.example.chronoping.enums.NotificationStatus;
import com.example.chronoping.repository.NotificationRepository;
import com.example.chronoping.repository.NotificationStatusCountProjection;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationStatsServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;

    private NotificationStatsServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new NotificationStatsServiceImpl(notificationRepository);
    }

    @Test
    void getStats_returnsCountersPerStatus() {
        when(notificationRepository.countActive()).thenReturn(120L);
        when(notificationRepository.countByStatus())
                .thenReturn(List.of(
                        projection(NotificationStatus.SCHEDULED, 25L),
                        projection(NotificationStatus.SENT, 80L),
                        projection(NotificationStatus.FAILED, 10L),
                        projection(NotificationStatus.CANCELLED, 5L)));

        var stats = service.getStats();

        assertThat(stats.getTotal()).isEqualTo(120);
        assertThat(stats.getScheduled()).isEqualTo(25);
        assertThat(stats.getProcessing()).isZero();
        assertThat(stats.getSent()).isEqualTo(80);
        assertThat(stats.getFailed()).isEqualTo(10);
        assertThat(stats.getCancelled()).isEqualTo(5);
    }

    private NotificationStatusCountProjection projection(NotificationStatus status, long count) {
        return new NotificationStatusCountProjection() {
            @Override
            public NotificationStatus getStatus() {
                return status;
            }

            @Override
            public long getCount() {
                return count;
            }
        };
    }
}
