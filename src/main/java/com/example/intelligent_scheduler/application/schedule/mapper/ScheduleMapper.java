package com.example.intelligent_scheduler.application.schedule.mapper;

import com.example.intelligent_scheduler.application.schedule.dto.ScheduleResponse;
import com.example.intelligent_scheduler.domain.entity.Schedule;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.time.ZoneId;

@Component
// lay du lieu tu entity schedule va cùng lúc đó lấy title của task để trả về cho client
public class ScheduleMapper {
    public ScheduleResponse toScheduleResponse(Schedule schedule, ZoneId zoneId) {
        if(schedule == null) return null;
        // neu schedule co gan voi task thi lay title cua task, neu khong co thi de null
        String title = schedule.getTitle(); // Ưu tiên lấy title thật của Schedule trước
        if (title == null || title.trim().isEmpty()) {
            // Nếu Schedule không có title, thử lấy của Task. Nếu ko có Task, lấy mặc định.
            title = (schedule.getTask() != null) ? schedule.getTask().getTitle() : "Sự kiện tự do";
        }
        Long taskId = (schedule.getTask() != null) ? schedule.getTask().getId() : null;
        // Ép múi giờ linh hoạt dựa trên ZoneId truyền vào
        OffsetDateTime normalizedStartTime = schedule.getStartTime().atZoneSameInstant(zoneId).toOffsetDateTime();
        OffsetDateTime normalizedEndTime = schedule.getEndTime().atZoneSameInstant(zoneId).toOffsetDateTime();
        return new ScheduleResponse(
                schedule.getId(),
                taskId,
                title,
                normalizedStartTime,
                normalizedEndTime,
                schedule.getStatus(),
                schedule.getType()
        );
    }
    // 2. Hàm mapping mặc định (Dùng cho API POST lúc vừa tạo xong, không cần ép múi giờ lại)
    public ScheduleResponse toScheduleResponse(Schedule schedule) {
        // Mặc định giữ nguyên múi giờ đang lưu trong DB
        return toScheduleResponse(schedule, schedule.getStartTime().getOffset());
    }
}
