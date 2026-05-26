package com.example.intelligent_scheduler.infrastructure.ai;

import com.example.intelligent_scheduler.application.schedule.dto.ScheduleRequest;
import com.example.intelligent_scheduler.application.schedule.dto.TimeSlot;
import com.example.intelligent_scheduler.application.schedule.service.ScheduleService;
import com.example.intelligent_scheduler.domain.enums.ScheduleType;
import dev.langchain4j.agent.tool.P;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import dev.langchain4j.agent.tool.Tool;

import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Component
public class ScheduleTool {
    private final ScheduleService scheduleService;
    private final Set<String> executedToolKeys = ConcurrentHashMap.newKeySet();
    public ScheduleTool(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }


    @Tool("""
Find available free schedule slots for the user.

STRICT RULES:

- Call this tool only ONCE per user request.
- Never retry this tool.
- Never call this tool again after receiving a result.
- Use the returned data EXACTLY as provided.
- Never invent or modify time slots.
- The tool result is final and authoritative.

DATE RULES:
- Use the exact date mentioned by the user.
- Date format MUST be yyyy-MM-dd.
- Example:
  User says: 2/6/2026
  You must pass: 2026-06-02
""")
    public String findFreeSlots(
            @P("""
        Target date in yyyy-MM-dd format.
        Example: 2026-06-02
        """)
            String date,

            @P("""
        Required duration in minutes.
        Example: 60, 90, 120
        """)
            Long durationMinutes
    ) {

        try {

            // ===== AUTH =====
            Authentication authentication =
                    SecurityContextHolder.getContext().getAuthentication();

            if (!(authentication.getPrincipal() instanceof Jwt jwt)) {

                return """
            {
              "status": "ERROR",
              "message": "Invalid authentication",
              "slots": []
            }
            """;
            }

            UUID userId = UUID.fromString(jwt.getSubject());

            // ===== VALIDATE DATE =====
            LocalDate parsedDate = LocalDate.parse(date);

            // ===== FIND SLOTS =====
            List<TimeSlot> freeSlots =
                    scheduleService.findFreeSlots(
                            userId,
                            parsedDate,
                            durationMinutes
                    );

            // ===== DEBUG =====
            System.out.println("=== TOOL RESULT ===");

            freeSlots.forEach(slot -> {
                System.out.println(
                        slot.startTime() + " -> " + slot.endTime()
                );
            });

            // ===== EMPTY =====
            if (freeSlots.isEmpty()) {

                return """
            {
              "status": "NO_AVAILABLE_SLOTS",
              "message": "No available slots found",
              "slots": []
            }
            """;
            }

            // ===== JSON RESULT =====
            String slotsJson = freeSlots.stream()
                    .map(slot -> """
                    {
                      "start": "%s",
                      "end": "%s"
                    }
                    """.formatted(
                            slot.startTime(),
                            slot.endTime()
                    ))
                    .collect(Collectors.joining(","));

            return """
        {
          "status": "SUCCESS",
          "message": "Available slots found",
          "slots": [
            %s
          ]
        }
        """.formatted(slotsJson);

        }
        catch (DateTimeParseException e) {

            return """
        {
          "status": "INVALID_DATE",
          "message": "Date must use yyyy-MM-dd format",
          "slots": []
        }
        """;
        }
        catch (Exception e) {

            e.printStackTrace();

            return """
        {
          "status": "ERROR",
          "message": "Unexpected internal error",
          "slots": []
        }
        """;
        }
    }


    @Tool("Sắp xếp/Tạo một sự kiện mới vào lịch của người dùng. " +
            "Đầu vào bắt buộc: title (tên sự kiện), startTime (thời gian bắt đầu, ISO 8601), endTime (thời gian kết thúc, ISO 8601).")
    public String createSchedule(String title, String startTime, String endTime) {
        // tự động lấy UserId từ SecurityContext, không cần truyền vào
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Jwt jwt = (Jwt) authentication.getPrincipal();
        UUID userId = UUID.fromString(jwt.getSubject());
        try {
            // 2. Khởi tạo đối tượng Request DTO mà hàm service của bạn yêu cầu
            // 💡 Hãy thay 'CreateScheduleRequest' bằng tên Class DTO thật trong dự án của bạn (ví dụ: ScheduleRequest, PlanRequest...)
            OffsetDateTime start = parseDateTime(startTime);
            OffsetDateTime end = parseDateTime(endTime);
            ScheduleType type = determineScheduleType(start, end);
            ScheduleRequest request = new ScheduleRequest(null, title, start, end, type);
            scheduleService.createSchedule(userId, request);
            return "Sự kiện '" + title + "' đã được tạo thành công từ " + startTime + " đến " + endTime + ".";
        } catch (Exception e) {
            e.printStackTrace();
            // Bắt lỗi chung, có thể là lỗi trùng lịch hoặc lỗi định dạng thời gian
            return "Không thể tạo sự kiện '" + title + "': " + e.getMessage();
        }
    }

    //method helper schedule type
    private ScheduleType determineScheduleType(OffsetDateTime start, OffsetDateTime end) {
        Long hour = Duration.between(start, end).toHours();
        // 1. kiem tra ALL_DAY
        boolean isMidNight = start.toLocalTime().equals(LocalTime.MIDNIGHT) || start.toLocalTime().equals(LocalTime.of(0, 0));
        if(isMidNight && hour >= 23 && hour <= 24) {
            return ScheduleType.ALL_DAY;
        }
        if(hour > 24) {
            return ScheduleType.MULTI_DAY;
        }
        if(hour >= 8) {
            return ScheduleType.LONG_EVENT;
        }
        return ScheduleType.TIME_BLOCK;
    }
    private OffsetDateTime parseDateTime(String dateTime) {
        try{
            return OffsetDateTime.parse(dateTime);
        }
        catch(Exception e) {
            LocalDateTime localDateTime = LocalDateTime.parse(dateTime);
            return localDateTime.atZone(ZoneId.systemDefault()).toOffsetDateTime();
        }
    }
}
