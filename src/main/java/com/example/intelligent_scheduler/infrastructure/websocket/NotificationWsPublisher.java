package com.example.intelligent_scheduler.infrastructure.websocket;

import com.example.intelligent_scheduler.application.notification.dto.NotificationPayload;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationWsPublisher {

    private final SimpMessagingTemplate template;
    private final SimpUserRegistry userRegistry;

    public boolean publishToUser(String userId, NotificationPayload payload) {
        var user = userRegistry.getUser(userId);
        if (user == null || !user.hasSessions()) {
            log.warn("[WS] User {} not connected, skip push notificationId={}", userId, payload.id());
            return false;
        }
        template.convertAndSendToUser(
                userId,
                "/queue/notifications",
                payload
        );
        log.info("[WS] Sent notification to user={}, payloadId={}, type={}",
                userId, payload.id(), payload.type());
        return true;
    }
}
