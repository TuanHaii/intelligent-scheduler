package com.example.intelligent_scheduler.application.chat.service.impl;

import com.example.intelligent_scheduler.application.chat.dto.response.ConversationDetailResponse;
import com.example.intelligent_scheduler.application.chat.dto.response.MessageResponse;
import com.example.intelligent_scheduler.application.chat.service.ConversationService;
import com.example.intelligent_scheduler.domain.entity.Conversation;
import com.example.intelligent_scheduler.domain.entity.Message;
import com.example.intelligent_scheduler.infrastructure.repository.ConversationRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class ConversationServiceImpl implements ConversationService {
    private final ConversationRepository conversationRepository;

    public ConversationServiceImpl(ConversationRepository conversationRepository) {
        this.conversationRepository = conversationRepository;
    }

    @Override
    public Conversation createConversation(UUID userId, String title){
        Conversation conversation = Conversation.builder()
                .userId(userId)
                .title(title != null ? title : " Cuộc hội thoại mới")
                .build();
        return conversationRepository.save(conversation);
    }

    // lay session chat theo userId
    @Override
    public List<Conversation> getConversationsByUserId(UUID userId){
        return conversationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }


    @Override
    @Transactional
    public ConversationDetailResponse getConversationById(UUID userId,Long conversationId) {

        Conversation conversation = conversationRepository
                .findByIdAndUserId(conversationId, userId)
                .orElseThrow(() ->
                        new RuntimeException("Conversation not found")
                );
        List<MessageResponse> messages = conversation.getMessages()
                .stream()
                .sorted(Comparator.comparing(Message::getCreatedAt))
                .map(message -> new MessageResponse(
                        message.getId(),
                        message.getRole().name(),
                        message.getContent(),
                        message.getCreatedAt()
                ))
                .toList();

        return new ConversationDetailResponse(
                conversation.getId(),
                conversation.getTitle(),
                messages
        );
    }
}
