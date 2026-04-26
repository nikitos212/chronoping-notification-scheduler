package com.example.chronoping.dto.response;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class NotificationStatsResponse {
    long total;
    long scheduled;
    long processing;
    long sent;
    long failed;
    long cancelled;
}
