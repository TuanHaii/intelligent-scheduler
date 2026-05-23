package com.example.intelligent_scheduler.domain.enums;

public enum ScheduleType {
    TIME_BLOCK, // Lịch ngắn, render trong lưới giờ (< 8h)
    ALL_DAY,    // Lịch cả ngày, render trên Header (Thường trùng khớp 1 ngày)
    LONG_EVENT, // Duration: >= 8h && < 24h
    MULTI_DAY   // Lịch kéo dài nhiều ngày, render trên Header vắt ngang các cột (> 24h)
}
