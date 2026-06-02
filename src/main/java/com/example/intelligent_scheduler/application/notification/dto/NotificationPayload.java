package com.example.intelligent_scheduler.application.notification.dto;

import java.time.OffsetDateTime;

public record NotificationPayload(
        Long id,
        String type,
        String content,
        Long scheduleId,
        OffsetDateTime scheduledAt
) {
}
