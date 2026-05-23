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
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class ScheduleTool {
    private final ScheduleService scheduleService;
    public ScheduleTool(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }


    @Tool("Tìm kiếm các khung giờ rảnh trong ngày để lên lịch. " +
            "Đầu vào bắt buộc: date (YYYY-MM-DD) và durationMinutes (số phút).")
    public String findFreeSlots(String date, Long durationMinutes) {
        // tự động lấy UserId từ SecurityContext, không cần truyền vào
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Jwt jwt = (Jwt) authentication.getPrincipal();
        UUID userId = UUID.fromString(jwt.getSubject());
        List<TimeSlot> freeSlots = scheduleService.findFreeSlots(userId, LocalDate.parse(date), durationMinutes);
        // 2. Chuyển đổi danh sách sang chuỗi văn bản thuần túy cho AI dễ đọc
        if (freeSlots == null || freeSlots.isEmpty()) {
            return "Ngày " + date + " không còn khoảng thời gian rảnh nào đủ " + durationMinutes + " phút.";
        }

        // Ví dụ kết quả sinh ra: "Từ 08:00 đến 10:00, Từ 14:00 đến 16:00"
        return freeSlots.stream()
                .map(slot -> "Từ " + slot.startTime().toLocalTime() + " đến " + slot.endTime().toLocalTime())
                .collect(Collectors.joining(", "));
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
