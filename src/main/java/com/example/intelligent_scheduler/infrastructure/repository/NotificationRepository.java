package com.example.intelligent_scheduler.infrastructure.repository;

import com.example.intelligent_scheduler.domain.entity.Notification;
import com.example.intelligent_scheduler.domain.enums.NotificationType;


import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository{
    // đã tồn tại reminder cùng schedule/scheduleAt hay chưa
    boolean existsReminder(UUID userId, Long scheduleId, NotificationType type, OffsetDateTime scheduledAt);


    //List<Notification> findPendingToSend(OffsetDateTime now, Pageable pageable);


    Notification save(Notification notification);

    // lấy các notification đến hạn gửi realtime
    List<Notification> findPendingToSend(OffsetDateTime now, int limit);

    // update send_at voi dieu kien send_at is null de tranh gui trung

    boolean markAsSent(Long notificationId, OffsetDateTime sentAt);


    List<Notification> findByUserId(UUID userId, int limit);



    Optional<Notification> findById(Long id);

    boolean markAsRead(UUID userId, Long notificationId);

    List<Notification> findPendingRetry(OffsetDateTime retryAfter, int limit);

    boolean claimAttempt(Long id, OffsetDateTime now);
}
