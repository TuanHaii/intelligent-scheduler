package com.example.intelligent_scheduler.application.notification.service;

import java.time.OffsetDateTime;
import java.util.UUID;

public interface NotificationService {
    void enqueueReminder15m(UUID userId, Long scheduleId, OffsetDateTime scheduleStart, String title);

}
