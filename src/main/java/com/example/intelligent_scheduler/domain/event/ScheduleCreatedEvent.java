package com.example.intelligent_scheduler.domain.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
public class ScheduleCreatedEvent extends ApplicationEvent {
    private final Long scheduleId;
    private final UUID userId;
    private final String title;
    private final OffsetDateTime startTime;
    private final OffsetDateTime endTime;

    public ScheduleCreatedEvent(Object source, Long scheduleId, UUID userId, String title, OffsetDateTime startTime, OffsetDateTime endTime) {
        super(source);
        this.scheduleId = scheduleId;
        this.userId = userId;
        this.title = title;
        this.startTime = startTime;
        this.endTime = endTime;
    }
}
