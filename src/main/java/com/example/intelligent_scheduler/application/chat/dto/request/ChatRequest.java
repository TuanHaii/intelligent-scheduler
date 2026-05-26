package com.example.intelligent_scheduler.application.chat.dto.request;

import jakarta.validation.constraints.NotNull;

public record ChatRequest(
        @NotNull(message = "Message không được để trống")
        String message,

        Long conversationId
) {
}
