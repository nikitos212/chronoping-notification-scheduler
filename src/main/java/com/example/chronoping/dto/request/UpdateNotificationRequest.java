package com.example.chronoping.dto.request;

import com.example.chronoping.enums.NotificationChannel;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateNotificationRequest {

    @Size(min = 3, max = 255)
    private String recipient;

    private NotificationChannel channel;

    @Size(max = 120)
    private String subject;

    @Size(min = 1, max = 2000)
    private String message;

    @Future
    private LocalDateTime scheduledAt;

    @Min(0)
    @Max(10)
    private Integer maxRetries;
}
