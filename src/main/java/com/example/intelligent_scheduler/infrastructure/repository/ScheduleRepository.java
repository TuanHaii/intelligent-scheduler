package com.example.intelligent_scheduler.infrastructure.repository;

import com.example.intelligent_scheduler.domain.entity.Schedule;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface ScheduleRepository extends JpaRepository<Schedule, Long> {
    // quét toàn bộ lịch theo thời gian hiển thị, loại bỏ lịch đã xóa
    // sắp xếp tăng dần theo startTime
    @Query("""
            SELECT s FROM Schedule s WHERE s.user.id = :userId
                AND s.startTime < :end
                AND s.endTime > :start
                AND s.deletedAt IS NULL
            ORDER BY s.startTime ASC
            """)
    List<Schedule> findSchedulesInWindow(
            @Param("userId") UUID userId,
            @Param("start") OffsetDateTime start,
            @Param("end") OffsetDateTime end
    );


    // lay danh sach lich trong 1 khoang thoi gian
    @Query("SELECT s FROM Schedule s LEFT JOIN FETCH s.task " +
           "WHERE s.user.id = :userId " +
           "AND s.startTime >= :start AND s.startTime <= :end " +
           "ORDER BY s.startTime ASC")
    List<Schedule> findByUserIdAndStartTimeBetweenOrderByStartTimeAsc(@Param("userId") UUID userId,
                                                                      @Param("start") OffsetDateTime start,
                                                                      @Param("end") OffsetDateTime end);


    // Thuat toan check trung lich
    // tra ve true neu co lich trung
    @Query("""
    SELECT CASE WHEN COUNT(s) > 0  THEN true ELSE false END
    FROM Schedule s
    WHERE s.user.id = :userId
        AND s.startTime < :newEnd
        AND s.endTime > :newStart
    """)
    boolean hasConflict(
            @Param("userId") UUID userId,
            @Param("newStart") OffsetDateTime newStart,
            @Param("newEnd") OffsetDateTime newEnd
    );

    // check conflict khi update lich, bo qua lich dang duoc cap nhat
    @Query("""
            SELECT COUNT(s) > 0 FROM Schedule s WHERE s.user.id = :userId
            AND s.id != :excludeScheduleId
            AND s.startTime < :endTime AND s.endTime > :startTime
            AND s.deletedAt IS NULL
            """)

    boolean hasConflictForUpdate(
            @Param("userId") UUID userId,
            @Param("excludeScheduleId") Long excludeScheduleId,
            @Param("startTime") OffsetDateTime startTime,
            @Param("endTime") OffsetDateTime endTime
    );

    // get schedule by id
    Schedule findByIdAndUserId(Long scheduleId, UUID userId);


    @Query("SELECT s FROM Schedule s " +
           "WHERE s.user.id = :userId " +
           "AND s.startTime < :dayEnd " +
           "AND s.endTime > :dayStart " +
           "ORDER BY s.startTime ASC")
    List<Schedule> findOverlappingSchedules(
            @Param("userId") UUID userId,
            @Param("dayStart") OffsetDateTime dayStart,
            @Param("dayEnd") OffsetDateTime dayEnd
    );


    // lọc deleted và status
    // NOTE: NOTE_EXISTS now checks whether ANY REMINDER_15M exists for this schedule (regardless of sentAt),
    // to avoid creating duplicate notifications for the same schedule.
    @Query("""
    SELECT s
    FROM Schedule s
    WHERE s.deletedAt IS NULL
      AND s.startTime >= :from
      AND s.startTime < :to
      AND s.status = com.example.intelligent_scheduler.domain.enums.ScheduleStatus.PLANNED
      AND NOT EXISTS (
            SELECT 1
            FROM Notification n
            WHERE n.scheduleId = s.id
              AND n.type = com.example.intelligent_scheduler.domain.enums.NotificationType.REMINDER_15M
      )
    ORDER BY s.startTime ASC
""")
    List<Schedule> findSchedulesNeedReminder(
            @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to
    );


}