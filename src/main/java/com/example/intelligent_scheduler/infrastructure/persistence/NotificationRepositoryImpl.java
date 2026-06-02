package com.example.intelligent_scheduler.infrastructure.persistence;

import com.example.intelligent_scheduler.domain.entity.Notification;
import com.example.intelligent_scheduler.domain.enums.NotificationType;
import com.example.intelligent_scheduler.infrastructure.jpa.SpringDataNotificationJpaRepository;
import com.example.intelligent_scheduler.infrastructure.repository.NotificationRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class NotificationRepositoryImpl implements NotificationRepository {

    private final SpringDataNotificationJpaRepository jpa;

    @Override
    public boolean existsReminder(UUID userId, Long scheduleId, NotificationType type, OffsetDateTime scheduledAt) {
        return jpa.existsByUserIdAndScheduleIdAndTypeAndScheduledAt(userId, scheduleId, type, scheduledAt);
    }

    @Override
    public Notification save(Notification notification) {
        return jpa.save(notification);
    }

    @Override
    public List<Notification> findPendingToSend(OffsetDateTime now, int limit) {
        return jpa.findPendingToSend(now, PageRequest.of(0, limit));
    }

    @Override
    @Transactional
    public boolean markAsSent(Long notificationId, OffsetDateTime sentAt) {
        // rows affected = 1 => đánh dấu sent thành công => đảm bảo không gửi trùng
        return jpa.markAsSent(notificationId, sentAt) == 1;
    }

    @Override
    public List<Notification> findByUserId(UUID userId, int limit) {
        return jpa.findByUser(userId, PageRequest.of(0, limit));
    }

    @Override
    public Optional<Notification> findById(Long id) {
        return jpa.findById(id);
    }

    @Override
    @Transactional
    public boolean markAsRead(UUID userId, Long notificationId) {
        return jpa.markAsRead(userId, notificationId) == 1;
    }

    @Override
    public List<Notification> findPendingRetry(OffsetDateTime retryAfter, int limit) {
        return jpa.findPendingRetry(retryAfter, PageRequest.of(0, limit));
    }

    @Override
    @Transactional
    public boolean claimAttempt(Long notificationId, OffsetDateTime attemptAt) {
        return jpa.claimAttempt(notificationId, attemptAt) == 1;
    }
}
