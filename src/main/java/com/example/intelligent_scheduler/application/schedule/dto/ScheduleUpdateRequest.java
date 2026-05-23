package com.example.intelligent_scheduler.application.schedule.dto;

import com.example.intelligent_scheduler.domain.enums.ScheduleStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;

public record ScheduleUpdateRequest(
        // taskId can null if đây là sự kiện tạo tự do
        Long taskId,


        String title,

        @NotNull(message = "Thời gian bắt đầu không được để trống")
        OffsetDateTime startTime,

        @NotNull(message = "Thời gian kết thúc không được để trống")
        OffsetDateTime endTime,

        ScheduleStatus status
) {
}
