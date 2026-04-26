package com.example.chronoping.controller;

import com.example.chronoping.dto.request.CreateNotificationRequest;
import com.example.chronoping.dto.request.RescheduleNotificationRequest;
import com.example.chronoping.dto.request.UpdateNotificationRequest;
import com.example.chronoping.dto.response.NotificationAttemptResponse;
import com.example.chronoping.dto.response.NotificationResponse;
import com.example.chronoping.dto.response.NotificationStatsResponse;
import com.example.chronoping.dto.response.ProcessDueSummaryResponse;
import com.example.chronoping.enums.NotificationChannel;
import com.example.chronoping.enums.NotificationStatus;
import com.example.chronoping.service.NotificationAttemptService;
import com.example.chronoping.service.NotificationProcessingService;
import com.example.chronoping.service.NotificationService;
import com.example.chronoping.service.NotificationStatsService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationProcessingService notificationProcessingService;
    private final NotificationAttemptService notificationAttemptService;
    private final NotificationStatsService notificationStatsService;

    @PostMapping
    public ResponseEntity<NotificationResponse> createNotification(@Valid @RequestBody CreateNotificationRequest request) {
        NotificationResponse response = notificationService.createNotification(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public NotificationResponse getNotificationById(@PathVariable UUID id) {
        return notificationService.getNotificationById(id);
    }

    @GetMapping
    public Page<NotificationResponse> getNotifications(
            @RequestParam(required = false) NotificationStatus status,
            @RequestParam(required = false) NotificationChannel channel,
            @RequestParam(required = false) String recipient,
            @PageableDefault(size = 10, sort = "scheduledAt", direction = Sort.Direction.ASC) Pageable pageable) {
        return notificationService.getNotifications(status, channel, recipient, pageable);
    }

    @PatchMapping("/{id}")
    public NotificationResponse updateNotification(@PathVariable UUID id, @Valid @RequestBody UpdateNotificationRequest request) {
        return notificationService.updateNotification(id, request);
    }

    @PostMapping("/{id}/cancel")
    public NotificationResponse cancelNotification(@PathVariable UUID id) {
        return notificationService.cancelNotification(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNotification(@PathVariable UUID id) {
        notificationService.deleteNotification(id);
    }

    @PostMapping("/process-due")
    public ProcessDueSummaryResponse processDueNotifications() {
        return notificationProcessingService.processDueNotifications();
    }

    @GetMapping("/{id}/attempts")
    public List<NotificationAttemptResponse> getNotificationAttempts(@PathVariable UUID id) {
        return notificationAttemptService.getAttempts(id);
    }

    @PostMapping("/{id}/reschedule")
    public NotificationResponse rescheduleNotification(
            @PathVariable UUID id,
            @Valid @RequestBody RescheduleNotificationRequest request) {
        return notificationService.rescheduleNotification(id, request);
    }

    @GetMapping("/stats")
    public NotificationStatsResponse getStats() {
        return notificationStatsService.getStats();
    }
}
