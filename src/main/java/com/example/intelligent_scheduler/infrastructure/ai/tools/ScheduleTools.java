package com.example.intelligent_scheduler.infrastructure.ai.tools;

import com.example.intelligent_scheduler.application.chat.utils.DateResolver;
import com.example.intelligent_scheduler.application.schedule.dto.ScheduleRequest;
import com.example.intelligent_scheduler.application.schedule.dto.TimeSlot;
import com.example.intelligent_scheduler.application.schedule.service.ScheduleService;
import com.example.intelligent_scheduler.domain.enums.ScheduleType;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ScheduleTools {
    private static final Logger log = LoggerFactory.getLogger(DateResolver.class);

    private final ScheduleService scheduleService;

    @Tool("""
        Find available free schedule slots for the current user.
        RULES:
            - Call this tool only once per request
            - Never retry tool execution
            - Never invent schedule data
            - Use returned data exactly as provided
            - Pass user's original date expression directly
    
         Examples:
            - today
            - tomorrow
            - next monday
            - 2026-05-30
            - ngày mai
            - thứ 2
    """)
    public String findFreeSlots(
            @P("  User date expression.\n" +
                    "                Examples:\n" +
                    "                - today\n" +
                    "                - tomorrow\n" +
                    "                - next monday\n" +
                    "                - 2026-05-30\n" +
                    "                - ngày mai\n" +
                    "                - thứ 2") String date,
            @P("Duration in minutes") Long durationMinutes
    ) {
        try {
            Authentication authentication =
                    SecurityContextHolder.getContext().getAuthentication();

            Jwt jwt = (Jwt) authentication.getPrincipal();

            UUID userId = UUID.fromString(jwt.getSubject());
            LocalDate resolvedDate = DateResolver.resolveDate(date);
            List<TimeSlot> freeSlots =
                    scheduleService.findFreeSlots(
                            userId,
                            resolvedDate,
                            durationMinutes
                    );

            if (freeSlots.isEmpty()) {
                return """
                    STATUS: SUCCESS
                    
                    DATE:
                    %s
                    
                    AVAILABLE_SLOTS:
                    NONE
                    """.formatted(resolvedDate);
            }
            String slots =
                    freeSlots.stream()
                            .map(slot ->
                                    """
                                    {
                                      "start": "%s",
                                      "end": "%s"
                                    }
                                    """.formatted(
                                            slot.startTime(),
                                            slot.endTime()
                                    )
                            )
                            .collect(Collectors.joining(",\n"));

            return """
                STATUS: SUCCESS
                
                DATE:
                %s
                
                AVAILABLE_SLOTS:
                [
                %s
                ]
                """.formatted(
                    resolvedDate,
                    slots
            );
        } catch (Exception e) {

            log.error("Error in findFreeSlots: input date={}, durationMinutes={}, error={}", date, durationMinutes, e.getMessage(), e);

            return """
            STATUS: ERROR
            
            MESSAGE:
            Failed to resolve date or calculate free slots.
            Reason: %s
            
            Please try with a different date format (e.g., 2026-05-29 or "tomorrow").
            """.formatted(e.getMessage());
        }
    }

    // book schedule tool
    @Tool("""
        Book a schedule for the current user.

        RULES:
        - Call this tool only when title, startTime, and endTime are all available.
        - Do not call this tool repeatedly for the same request.
        - If the schedule conflicts, return the conflict result from backend directly.
        - Use ISO-8601 datetime strings.
        - Never invent schedule data.
    """)
    public String bookSchedule(
            @P("Schedule title") String title,
            @P("Start time in ISO-8601 format, example: 2026-05-29T09:00:00+07:00")
            String startTime,
            @P("End time in ISO-8601 format, example: 2026-05-29T10:00:00+07:00")
            String endTime,
            @P("Optional task id")
            Long taskId
    ) {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
                return toResult(false, "ERROR", null, "Invalid authentication", startTime, endTime);
            }
            UUID userId = UUID.fromString(jwt.getSubject());
            OffsetDateTime start = parseDateTime(startTime);
            OffsetDateTime end = parseDateTime(endTime);
            if (start.isAfter(end))
                return toResult(false, "INVALID_TIME_RANGE", null,
                        "Thời gian bắt đầu phải trước thời gian kết thúc", startTime, endTime);
            ScheduleType type = determineScheduleType(start, end);
            ScheduleRequest request = new ScheduleRequest(taskId, title, start, end, type);
            var created = scheduleService.createSchedule(userId, request);
            return """
                    {
                      "success": true,
                      "status": "BOOKED",
                      "scheduleId": %s,
                      "message": "Schedule created successfully",
                      "startTime": "%s",
                      "endTime": "%s"
                    }
                    """.formatted(
                    created.id(),
                    created.startTime(),
                    created.endTime()
            );
        } catch (Exception e) {
            log.error("Error in bookSchedule: title={}, startTime={}, endTime={}, taskId={}",
                    title, startTime, endTime, taskId, e);

            String msg = e.getMessage() != null ? e.getMessage() : "Internal error";
            return toResult(false, "ERROR", null, msg, startTime, endTime);
        }
    }
    private String toResult(boolean success, String status, Long scheduleId, String message, String startTime, String endTime) {
        return """
            {
              "success": %s,
              "status": "%s",
              "scheduleId": %s,
              "message": "%s",
              "startTime": "%s",
              "endTime": "%s"
            }
            """.formatted(
                success,
                status,
                scheduleId == null ? "null" : scheduleId.toString(),
                escapeJson(message),
                escapeJson(startTime),
                escapeJson(endTime)
        );
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private ScheduleType determineScheduleType(OffsetDateTime start, OffsetDateTime end) {
        long hours = java.time.Duration.between(start, end).toHours();
        boolean isMidnight = start.toLocalTime().equals(java.time.LocalTime.MIDNIGHT);

        if (isMidnight && hours >= 23 && hours <= 24) {
            return ScheduleType.ALL_DAY;
        }
        if (hours > 24) {
            return ScheduleType.MULTI_DAY;
        }
        if (hours >= 8) {
            return ScheduleType.LONG_EVENT;
        }
        return ScheduleType.TIME_BLOCK;
    }

    private OffsetDateTime parseDateTime(String dateTime) {
        try {
            return OffsetDateTime.parse(dateTime);
        } catch (Exception e) {
            java.time.LocalDateTime localDateTime = java.time.LocalDateTime.parse(dateTime);
            return localDateTime.atZone(ZoneId.systemDefault()).toOffsetDateTime();
        }
    }


}