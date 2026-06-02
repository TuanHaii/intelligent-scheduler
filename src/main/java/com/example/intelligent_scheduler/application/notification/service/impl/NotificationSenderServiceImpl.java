package com.example.intelligent_scheduler.application.notification.service.impl;

import com.example.intelligent_scheduler.application.notification.dto.NotificationPayload;
import com.example.intelligent_scheduler.application.notification.service.NotificationSenderService;
import com.example.intelligent_scheduler.application.notification.service.NotificationService;
import com.example.intelligent_scheduler.domain.entity.Notification;
import com.example.intelligent_scheduler.infrastructure.repository.NotificationRepository;
import com.example.intelligent_scheduler.infrastructure.websocket.NotificationWsPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationSenderServiceImpl implements NotificationSenderService {
    private final NotificationRepository notificationRepository;
    private final NotificationWsPublisher wsPublisher;
    /**
     * Gửi các notification đến hạn:
     * - lấy pending (sent_at null, scheduled_at <= now)
     * - mark sent (atomic) rồi mới push WS để tránh gửi trùng
     */
    public void sendDueNotifications() {

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        // 1. Fresh notifications (chưa từng attempt)
        List<Notification> pending = notificationRepository.findPendingToSend(now, 200);
        log.info("[NOTI] fresh pending size={}", pending.size());
        processNotifications(pending, now);

        // 2. Retry notifications (đã attempt nhưng chưa gửi được, retryCount < 3)
        OffsetDateTime retryAfter = now.minusSeconds(30);
        List<Notification> retry = notificationRepository.findPendingRetry(retryAfter, 200);
        log.info("[NOTI] retry pending size={}", retry.size());
        processNotifications(retry, now);
    }

    private void processNotifications(List<Notification> notifications, OffsetDateTime now) {
        for (Notification n : notifications) {
            boolean claimed;
            try {
                claimed = notificationRepository.claimAttempt(n.getId(), now);
            } catch (Exception ex) {
                log.error("[NOTI] claimAttempt failed for id={}: {}", n.getId(), ex.getMessage(), ex);
                continue;
            }
            if (!claimed) {
                log.debug("[NOTI] claimAttempt not acquired for id={}", n.getId());
                continue;
            }

            NotificationPayload payload = new NotificationPayload(
                    n.getId(),
                    n.getType().name(),
                    n.getContent(),
                    n.getScheduleId(),
                    n.getScheduledAt()
            );

            try {
                boolean pushed = wsPublisher.publishToUser(n.getUserId().toString(), payload);
                if (pushed) {
                    boolean marked = notificationRepository.markAsSent(n.getId(), OffsetDateTime.now(ZoneOffset.UTC));
                    log.info("[NOTI] published and marked sent id={}, userId={}, markResult={}", n.getId(), n.getUserId(), marked);
                } else {
                    log.warn("[NOTI] user {} not connected, notification id={} NOT marked as sent, will retry later", n.getUserId(), n.getId());
                }
            } catch (Exception ex) {
                log.error("[NOTI] publish failed for id={}, will retry later: {}", n.getId(), ex.getMessage(), ex);
            }
        }
    }
}
