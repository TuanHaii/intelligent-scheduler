package com.example.intelligent_scheduler.infrastructure.ai;

import com.example.intelligent_scheduler.application.schedule.dto.ScheduleRequest;
import com.example.intelligent_scheduler.application.schedule.dto.TimeSlot;
import com.example.intelligent_scheduler.application.schedule.service.ScheduleService;
import com.example.intelligent_scheduler.domain.enums.ScheduleType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import dev.langchain4j.agent.tool.Tool;

import java.time.*;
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

        RULES:
        - Call this tool ONLY ONE TIME per user request.
        - DO NOT retry the tool.
        - After receiving the result, answer the user directly.
        - If no free slots are found, clearly tell the user no slots are available.
        - Do not call the same tool repeatedly.

        This tool already performs the full search process.
        The result returned by this tool is FINAL.
    """)
    public String findFreeSlots(String date, Long durationMinutes) {
        // tự động lấy UserId từ SecurityContext, không cần truyền vào
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication.getPrincipal() instanceof Jwt jwt)) {
            return """
        TOOL_EXECUTION_COMPLETED

        STATUS: ERROR

        FINAL_RESULT:
        Invalid authentication.

        DO NOT CALL THIS TOOL AGAIN.
        RESPOND DIRECTLY TO THE USER.
        """;
        }
        UUID userId = UUID.fromString(jwt.getSubject());
        String toolKey = userId + ":" + date + ":" + durationMinutes;

        if (!executedToolKeys.add(toolKey)) {
            return """
        TOOL_EXECUTION_COMPLETED

        STATUS: DUPLICATE_CALL

        FINAL_RESULT:
        Free slot has already been calculated for this request.

        DO NOT CALL THIS TOOL AGAIN.
        RESPOND DIRECTLY TO THE USER.
        """;
        }
        try {
            LocalDate parsedDate = LocalDate.parse(date);

        List<TimeSlot> freeSlots = scheduleService.findFreeSlots(userId, parsedDate, durationMinutes);
        // 2. Chuyển đổi danh sách sang chuỗi văn bản thuần túy cho AI dễ đọc

        if (freeSlots.isEmpty()) {
            return """
                        TOOL_EXECUTION_COMPLETED
                        
                        STATUS: NO_AVAILABLE_SLOTS
                        
                        AVAILABLE_SLOTS:
                        NONE
                        
                        FINAL_RESULT:
                        No available slots found for the requested date.
                        
                        DO NOT CALL THIS TOOL AGAIN.
                        RESPOND DIRECTLY TO THE USER.
                        """;
        }
        String slotsText = freeSlots.stream()
                .map(slot ->
                        "- " +
                                slot.startTime().toLocalTime() +
                                " -> " +
                                slot.endTime().toLocalTime()
                )
                .collect(Collectors.joining("\n"));
        // Ví dụ kết quả sinh ra: "Từ 08:00 đến 10:00, Từ 14:00 đến 16:00"
        return """
        TOOL_EXECUTION_COMPLETED

        STATUS: SUCCESS

        AVAILABLE_SLOTS:
        %s

        FINAL_RESULT:
        Free slots successfully found.

        DO NOT CALL THIS TOOL AGAIN.
        RESPOND DIRECTLY TO THE USER.
        """.formatted(slotsText);
        } catch(Exception e) {
            return """
            TOOL_EXECUTION_COMPLETED
    
            STATUS: INVALID_DATE
    
            FINAL_RESULT:
            Invalid date format.
            Use YYYY-MM-DD.
    
            DO NOT CALL THIS TOOL AGAIN.
            RESPOND DIRECTLY TO THE USER.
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
