package com.example.chronoping.dto.response;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ProcessDueSummaryResponse {
    int processed;
    int sent;
    int failed;
    int rescheduled;
}
