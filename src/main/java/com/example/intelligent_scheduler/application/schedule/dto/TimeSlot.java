package com.example.intelligent_scheduler.application.schedule.dto;

import java.time.OffsetDateTime;

public record TimeSlot(
        OffsetDateTime startTime,
        OffsetDateTime endTime
) {
}
