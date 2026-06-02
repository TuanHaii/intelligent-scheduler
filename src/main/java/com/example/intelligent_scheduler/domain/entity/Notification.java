package com.example.intelligent_scheduler.domain.entity;

import com.example.intelligent_scheduler.domain.enums.NotificationType;
import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "schedule_id")
    private Long scheduleId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private NotificationType type;

    @Column(name = "is_read")
    private Boolean isRead = false;

    // thoi diem du kien gui 15 phut
    @Column(name = "scheduled_at", nullable = false)
    private OffsetDateTime scheduledAt;

    // thoi diem da gui, null = chua gui
    @Column(name = "sent_at")
    private OffsetDateTime sentAt;

    @Column(name = "created_at")
    private OffsetDateTime createdAt;

    @Column(name = "retry_count", columnDefinition = "INTEGER DEFAULT 0")
    private Integer retryCount = 0;

    @Column(name = "last_attempt_at")
    private OffsetDateTime lastAttemptAt;
}
