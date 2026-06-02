package com.example.intelligent_scheduler.application.chat.dto.request;

public record BookScheduleRequest(
        String title,
        String startTime,
        String endTime,
        Long taskId,
        String timezone
) {
}
