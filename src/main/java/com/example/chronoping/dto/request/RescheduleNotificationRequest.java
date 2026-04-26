package com.example.chronoping.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RescheduleNotificationRequest {

    @NotNull
    @Future
    private LocalDateTime scheduledAt;
}
