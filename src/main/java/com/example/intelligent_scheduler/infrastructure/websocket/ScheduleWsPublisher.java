package com.example.intelligent_scheduler.infrastructure.websocket;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class ScheduleWsPublisher {
    private final SimpMessagingTemplate template;

    public void publishScheduleCreated(String userId, Long scheduleId, String title,
                                       OffsetDateTime startTime, OffsetDateTime endTime
    ) {
        log.debug("[WS] publishScheduleCreated called for user={}, scheduleId={}, title={}, startTime={}, endTime={}",
                userId, scheduleId, title, startTime, endTime);
        var payload = new ScheduleCreatedPayload(
                "schedule-created",
                scheduleId,
                title,
                startTime,
                endTime
        );
        log.debug("[WS] Payload built: type={}, scheduleId={}, title={}", payload.type, payload.scheduleId, payload.title);
        log.info("[WS] Sending schedule-created to user={}, destination=/queue/schedules/update", userId);
        template.convertAndSendToUser(
                userId,
                "/queue/schedules/update",
                payload
        );
        log.info("[WS] Successfully published schedule-created to user={}, scheduleId={}", userId, scheduleId);
    }
    public static class ScheduleCreatedPayload {
        public String type;
        public Long scheduleId;
        public String title;
        public OffsetDateTime startTime;
        public OffsetDateTime endTime;

        public ScheduleCreatedPayload(String type, Long scheduleId, String title,
                                      OffsetDateTime startTime, OffsetDateTime endTime) {
            this.type = type;
            this.scheduleId = scheduleId;
            this.title = title;
            this.startTime = startTime;
            this.endTime = endTime;
        }
    }
}
