package com.example.intelligent_scheduler.application.chat.dto.response;

import java.time.OffsetDateTime;

public record MessageResponse(
        Long id,
        String role,
        String content,
        OffsetDateTime createdAt
) {
}
