package com.example.chronoping.service.sender;

import com.example.chronoping.entity.Notification;

public interface NotificationSender {
    void send(Notification notification);
}
