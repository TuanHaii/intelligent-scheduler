package com.example.intelligent_scheduler.application.notification.service.impl;

import com.example.intelligent_scheduler.application.notification.service.NotificationService;
import com.example.intelligent_scheduler.domain.entity.Notification;
import com.example.intelligent_scheduler.domain.enums.NotificationType;
import com.example.intelligent_scheduler.infrastructure.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {
    private final NotificationRepository notificationRespository;

    public void enqueueReminder15m(UUID userId, Long scheduleId, OffsetDateTime scheduleStart, String title){
        OffsetDateTime scheduleAt = scheduleStart.withOffsetSameInstant(ZoneOffset.UTC).minusMinutes(15);
        boolean exists = notificationRespository.existsReminder(userId, scheduleId, NotificationType.REMINDER_15M, scheduleAt);
        if(exists){
            // da co thong bao khong tao lai
            return;
        }
        String content = String.format("Lịch trình '%s' của bạn sẽ bắt đầu sau 15 phút nữa. Hãy chuẩn bị nhé!", title);
        log.info("[REMINDER] creating notification for scheduleId={}, scheduledAt={}", scheduleId, scheduleAt);
        Notification notification = Notification.builder()
                .userId(userId)
                .scheduleId(scheduleId)
                .type(NotificationType.REMINDER_15M)
                .content(content)
                .isRead(false)
                .scheduledAt(scheduleAt)
                .sentAt(null)
                .retryCount(0)
                .lastAttemptAt(null)
                .createdAt(OffsetDateTime.now())
                .build();
        notificationRespository.save(notification);
    }
}
