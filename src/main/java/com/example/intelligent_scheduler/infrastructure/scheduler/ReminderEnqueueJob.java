package com.example.intelligent_scheduler.infrastructure.scheduler;


import com.example.intelligent_scheduler.application.notification.service.NotificationService;
import com.example.intelligent_scheduler.domain.entity.Schedule;
import com.example.intelligent_scheduler.infrastructure.repository.ScheduleRepository;
import com.example.intelligent_scheduler.infrastructure.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReminderEnqueueJob {
    private final ScheduleRepository scheduleRepository;
    private final NotificationService notificationService;
    // mỗi 1 phút:
     // lấy schedule sẽ bắt đầu trong khoảng 15m đến 16m nữa
    // tạo notification REMINDER_15M
    @Scheduled(fixedDelayString = "PT1M")
    public void enqueue15mReminders(){
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        OffsetDateTime from = now.plusMinutes(14);
        OffsetDateTime to = now.plusMinutes(17);
        List<Schedule> schedules = scheduleRepository.findSchedulesNeedReminder( from, to);
        log.info("[REMINDER] schedules found={}", schedules.size());
        for (Schedule schedule : schedules) {
            log.debug("[REMINDER] schedule id={}, userId={}, startTime={}, status={}",
                    schedule.getId(),
                    schedule.getUser() != null ? schedule.getUser().getId() : null,
                    schedule.getStartTime(),
                    schedule.getStatus());

            try {
                notificationService.enqueueReminder15m(
                        schedule.getUser().getId(),
                        schedule.getId(),
                        schedule.getStartTime(),
                        schedule.getTitle()
                );
                log.info("[REMINDER] enqueued notification for scheduleId={}, userId={}",
                        schedule.getId(), schedule.getUser().getId());
            } catch (Exception e) {
                log.error("[REMINDER] failed to enqueue for scheduleId={}: {}", schedule.getId(), e.getMessage(), e);
            }
        }
    }
}
