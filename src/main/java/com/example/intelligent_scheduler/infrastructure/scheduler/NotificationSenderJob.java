package com.example.intelligent_scheduler.infrastructure.scheduler;

import com.example.intelligent_scheduler.application.notification.service.NotificationSenderService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationSenderJob {

    private final NotificationSenderService senderService;

    // chạy thường xuyên hơn để realtime “mượt” (tuỳ bạn)
    @Scheduled(fixedDelayString = "PT10S")
    public void sendPending() {
        senderService.sendDueNotifications();
    }
}