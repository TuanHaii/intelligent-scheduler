package com.example.intelligent_scheduler.application.schedule.service;

import com.example.intelligent_scheduler.application.schedule.dto.ScheduleRequest;
import com.example.intelligent_scheduler.application.schedule.dto.ScheduleResponse;
import com.example.intelligent_scheduler.application.schedule.dto.ScheduleUpdateRequest;
import com.example.intelligent_scheduler.application.schedule.dto.TimeSlot;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

// interface Auth Service giúp định nghĩa phương thức  đăng ký và đăng nhập cho người dùng. Các phương thức này sẽ được triển khai trong lớp AuthServiceImpl để xử lý logic liên quan đến xác thực và quản lý token.
public interface ScheduleService {
    ScheduleResponse createSchedule(UUID userId, ScheduleRequest request );
    List<ScheduleResponse> getSchedules(UUID userId, OffsetDateTime start, OffsetDateTime end);
    ScheduleResponse getScheduleById(UUID userId, Long scheduleId);
    ScheduleResponse updateSchedule(UUID userId, Long scheduleId, ScheduleUpdateRequest request);
        void deleteSchedule(UUID userId, Long scheduleId);
    List<TimeSlot> findFreeSlots(UUID userId, LocalDate date, Long durationMinutes);
}
