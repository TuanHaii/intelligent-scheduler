package com.example.intelligent_scheduler.application.chat.dto.response;

public record BookScheduleResult(
        boolean success,
        String status,
        Long scheduleId,
        String message,
        String startTime,
        String endTime
) {
}
