package com.example.chronoping.service.impl;

import com.example.chronoping.entity.Notification;
import com.example.chronoping.service.sender.NotificationSender;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class LoggingNotificationSender implements NotificationSender {

    @Override
    public void send(Notification notification) {
        String subject = notification.getSubject() == null ? "(no subject)" : notification.getSubject();
        log.info(
                "Sending {} notification to {}: {}",
                notification.getChannel(),
                notification.getRecipient(),
                subject);
    }
}
