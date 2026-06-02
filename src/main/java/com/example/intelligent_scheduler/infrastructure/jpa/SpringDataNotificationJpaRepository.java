package com.example.intelligent_scheduler.infrastructure.jpa;

import com.example.intelligent_scheduler.domain.entity.Notification;
import com.example.intelligent_scheduler.domain.enums.NotificationType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface SpringDataNotificationJpaRepository extends JpaRepository<Notification, Long> {
    boolean existsByUserIdAndScheduleIdAndTypeAndScheduledAt(
            UUID userId, Long scheduleId, NotificationType type, OffsetDateTime scheduledAt
    );
    @Query("""
        select n from Notification n
        where n.scheduledAt <= :now
          and n.sentAt is null
          and n.lastAttemptAt is null
        order by n.scheduledAt asc
    """)
    List<Notification> findPendingToSend(@Param("now") OffsetDateTime now, org.springframework.data.domain.Pageable pageable);

    @Modifying
    @Query("""
        update Notification n
           set n.sentAt = :sentAt
         where n.id = :id
           and n.sentAt is null
    """)
    int markAsSent(@Param("id") Long id, @Param("sentAt") OffsetDateTime sentAt);

    @Query("""
        select n from Notification n
        where n.userId = :userId
        order by n.createdAt desc
    """)
    List<Notification> findByUser(@Param("userId") UUID userId, Pageable pageable);

    @Modifying
    @Query("""
        update Notification n
           set n.isRead = true
         where n.id = :id
           and n.userId = :userId
    """)
    int markAsRead(@Param("userId") UUID userId, Long id);


    // lấy notifications đã fail để retry lại (retry vô hạn, cách nhau 30s)
    @Query("""
    SELECT n FROM Notification n
    WHERE n.sentAt IS NULL
      AND n.lastAttemptAt IS NOT NULL
      AND n.lastAttemptAt < :retryAfter
    ORDER BY n.scheduledAt ASC
""")
    List<Notification> findPendingRetry(   @Param("retryAfter") OffsetDateTime retryAfter,
                                           Pageable pageable);

    // Claim an attempt atomically: increment retryCount and set lastAttemptAt only if sentAt is still null.
    @Modifying
    @Query("""
        update Notification n
           set n.retryCount = coalesce(n.retryCount, 0) + 1,
               n.lastAttemptAt = :attemptAt
         where n.id = :id
           and n.sentAt is null
    """)
    int claimAttempt(@Param("id") Long id, @Param("attemptAt") OffsetDateTime attemptAt);
}
