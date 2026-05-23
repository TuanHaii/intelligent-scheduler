package com.example.intelligent_scheduler.infrastructure.config;

import com.example.intelligent_scheduler.application.schedule.dto.TimeSlot;
import com.example.intelligent_scheduler.application.schedule.service.ScheduleService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

@Configuration
public class AiToolsConfig {
    //tạo record
    public record FreeSlotRequest(String date, Long durationMinutes){}
    @Bean
    @Description("Tìm kiếm các khung giờ rảnh trong ngày để lên lịch. Đầu vào cần ngày (YYYY-MM-DD) và thời lượng (phút).")
    public Function<FreeSlotRequest, List<TimeSlot>> findFreeSlotsTool(ScheduleService scheduleService) {
        return request -> {
            // 1. Tự động nội suy userId từ Token của người đang chat
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            Jwt jwt = (Jwt) authentication.getPrincipal();
            UUID userId = UUID.fromString(jwt.getClaimAsString("sub"));

            // 2. Chạy logic cốt lõi
            LocalDate date = LocalDate.parse(request.date());
            return scheduleService.findFreeSlots(userId, date, request.durationMinutes());
        };
    }

}
