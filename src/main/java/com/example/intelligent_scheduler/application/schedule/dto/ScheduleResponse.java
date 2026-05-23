package com.example.intelligent_scheduler.application.schedule.dto;

import com.example.intelligent_scheduler.domain.enums.ScheduleStatus;
import com.example.intelligent_scheduler.domain.enums.ScheduleType;

import java.time.OffsetDateTime;

public record ScheduleResponse(
    Long id,
    Long taskId,
    String taskTitle, // lay luon ten task
    OffsetDateTime startTime,
    OffsetDateTime endTime,
    ScheduleStatus status,
    ScheduleType type
) {

}
