package com.example.intelligent_scheduler.presentation.controller;

import com.example.intelligent_scheduler.application.schedule.dto.ScheduleRequest;
import com.example.intelligent_scheduler.application.schedule.dto.ScheduleResponse;
import com.example.intelligent_scheduler.application.schedule.dto.ScheduleUpdateRequest;
import com.example.intelligent_scheduler.application.schedule.dto.TimeSlot;
import com.example.intelligent_scheduler.application.schedule.service.ScheduleService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/schedules")
@RequiredArgsConstructor
public class ScheduleController {
    private final ScheduleService scheduleService;

    private UUID getUserId(Jwt jwt){
        return UUID.fromString(jwt.getClaimAsString("sub"));
    }

    // tao moi schedule
    @PostMapping
    public ResponseEntity<ScheduleResponse> createSchedule(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ScheduleRequest Request){
        UUID userId = getUserId(jwt);
        ScheduleResponse scheduleResponse = scheduleService.createSchedule(userId, Request);
        return ResponseEntity.status(HttpStatus.CREATED).body(scheduleResponse);
    }

    // get schedule
    @GetMapping
    public ResponseEntity<List<ScheduleResponse>> getSchedules(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String start,
            @RequestParam String end){
        // 1. "Sửa sai" cho Postman/Trình duyệt:
        // Nếu HTTP lỡ dịch nhầm dấu '+' thành khoảng trắng (' '), ta tự đổi ngược lại thành '+'
        String safeStart = start.replace(" ", "+");
        String safeEnd = end.replace(" ", "+");
        // 2. Tự parse an toàn bằng Java Code
        OffsetDateTime startTime;
        OffsetDateTime endTime;
        try{
            UUID userId = getUserId(jwt);
            startTime = OffsetDateTime.parse(safeStart);
            endTime = OffsetDateTime.parse(safeEnd);
            List<ScheduleResponse> schedules = scheduleService.getSchedules(userId, startTime, endTime);

            return ResponseEntity.ok(schedules);
        }
        catch(IllegalArgumentException e){
            // Ép hệ thống in toàn bộ "gia phả" của cái lỗi này ra Terminal!
            System.err.println("========== LỖI TẠI API GET SCHEDULES ==========");
            e.printStackTrace();
            System.err.println("===============================================");

            // Ném lại lỗi ra ngoài để luồng cũ không bị ảnh hưởng
            throw new RuntimeException(e);
        }
    }

    // get detail schedule
    @GetMapping("/{id}")
    public ResponseEntity<ScheduleResponse> getScheduleById(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id){
        UUID userId = getUserId(jwt);
        ScheduleResponse scheduleResponse = scheduleService.getScheduleById(userId, id);
        return ResponseEntity.ok(scheduleResponse);
    }

    //update schedule
    @PatchMapping("/{id}")
    public ResponseEntity<ScheduleResponse> updateScheduleById(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id
            , @Valid @RequestBody ScheduleUpdateRequest Request
    ){
        UUID userId = getUserId(jwt);
        ScheduleResponse scheduleResponse = scheduleService.updateSchedule(userId, id, Request);
        return ResponseEntity.ok(scheduleResponse);
    }

    // delete schedule
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteScheduleById(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") Long id
    ){
        UUID userId = getUserId(jwt);
        scheduleService.deleteSchedule(userId, id);
        return ResponseEntity.ok("Xóa lịch thành công!");
    }

    // API lấy lịch trống để lên lịch cho công việc mới, trả về danh sách các khoảng thời gian trống trong khoảng thời gian yêu cầu
    @GetMapping("/free-slots")
    public ResponseEntity<List<TimeSlot>> getFreeSlots(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam @Min(value = 1, message = "Thời lượng yêu cầu phải lớn hơn 0 phút") Long durationMinutes

            )
    {
        UUID userId = getUserId(jwt);
        List<TimeSlot> freeSlots = scheduleService.findFreeSlots(userId, date, durationMinutes);
        return ResponseEntity.ok(freeSlots);
    }
}
