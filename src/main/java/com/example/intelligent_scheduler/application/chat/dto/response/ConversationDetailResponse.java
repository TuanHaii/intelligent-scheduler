package com.example.intelligent_scheduler.application.chat.dto.response;

import java.util.List;

public record ConversationDetailResponse(
        Long id,
        String title,
        List<MessageResponse> messages
) {
}
