package com.example.chronoping.repository;

import com.example.chronoping.enums.NotificationStatus;

public interface NotificationStatusCountProjection {
    NotificationStatus getStatus();

    long getCount();
}
