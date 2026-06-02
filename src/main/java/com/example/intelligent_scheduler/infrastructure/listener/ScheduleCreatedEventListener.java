package com.example.intelligent_scheduler.infrastructure.listener;


import com.example.intelligent_scheduler.domain.event.ScheduleCreatedEvent;
import com.example.intelligent_scheduler.infrastructure.websocket.ScheduleWsPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class ScheduleCreatedEventListener {
    private final ScheduleWsPublisher scheduleWsPublisher;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onScheduleCreated(final ScheduleCreatedEvent event) {
        log.info("[EVENT] Received ScheduleCreatedEvent: scheduleId={}, userId={}, title={}, startTime={}, endTime={}",
                event.getScheduleId(), event.getUserId(), event.getTitle(), event.getStartTime(), event.getEndTime());
        try {
            log.debug("[EVENT] Calling scheduleWsPublisher.publishScheduleCreated for userId={}", event.getUserId());
            scheduleWsPublisher.publishScheduleCreated(
                    event.getUserId().toString(),
                    event.getScheduleId(),
                    event.getTitle(),
                    event.getStartTime(),
                    event.getEndTime()
            );
            log.info("[EVENT] Successfully published schedule-created to WS for user={}, scheduleId={}",
                    event.getUserId(), event.getScheduleId());
        } catch (Exception e) {
            log.error("[EVENT] Failed to publish ScheduleCreated event for scheduleId={}, userId={}: {}",
                    event.getScheduleId(), event.getUserId(), e.getMessage(), e);
        }
    }
}
