package com.example.chronoping.service;

import com.example.chronoping.dto.response.ProcessDueSummaryResponse;

public interface NotificationProcessingService {

    ProcessDueSummaryResponse processDueNotifications();
}
