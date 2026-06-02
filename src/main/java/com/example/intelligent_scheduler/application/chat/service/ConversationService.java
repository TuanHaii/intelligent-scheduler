package com.example.intelligent_scheduler.application.chat.service;

import com.example.intelligent_scheduler.application.chat.dto.response.ConversationDetailResponse;
import com.example.intelligent_scheduler.domain.entity.Conversation;

import java.util.List;
import java.util.UUID;

public interface ConversationService {
    // tao new session chat
    Conversation createConversation(UUID userId, String title);
    // lay session chat theo conversationId
    ConversationDetailResponse getConversationById(UUID userId,Long conversationId);
    // lay session chat theo userId
    List<Conversation> getConversationsByUserId(UUID userId);
}
