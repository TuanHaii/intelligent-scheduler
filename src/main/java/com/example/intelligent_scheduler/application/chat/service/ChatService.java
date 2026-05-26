package com.example.intelligent_scheduler.application.chat.service;

import java.util.UUID;

public interface ChatService {
    String processUserMessage(Long conversationId, String message);
}
