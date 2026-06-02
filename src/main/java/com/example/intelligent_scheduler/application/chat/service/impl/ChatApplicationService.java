package com.example.intelligent_scheduler.application.chat.service.impl;

import com.example.intelligent_scheduler.application.chat.service.ChatService;
import com.example.intelligent_scheduler.application.chat.utils.DateResolver;
import com.example.intelligent_scheduler.domain.entity.Conversation;
import com.example.intelligent_scheduler.domain.entity.Message;
import com.example.intelligent_scheduler.domain.entity.User;
import com.example.intelligent_scheduler.domain.enums.MessageRole;
import com.example.intelligent_scheduler.infrastructure.ai.assistant.SchedulerAssistant;
import com.example.intelligent_scheduler.infrastructure.repository.ConversationRepository;
import com.example.intelligent_scheduler.infrastructure.repository.MessageRepository;
import com.example.intelligent_scheduler.infrastructure.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ChatApplicationService implements ChatService {

    private final SchedulerAssistant assistant;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private static final Logger log = LoggerFactory.getLogger(DateResolver.class);

    public String chat(UUID userId, Long conversationId, String message) {
        Conversation conversation = conversationRepository.findById(conversationId).orElseThrow();
        // save message
        messageRepository.save(
                Message.builder()
                        .conversation(conversation)
                        .role(MessageRole.USER)
                        .content(message)
                        .createdAt(OffsetDateTime.now())
                        .build()
        );
        User user = userRepository.findById(userId).orElseThrow();
        String timeZone = user.getTimezone() != null ? user.getTimezone() : "Asia/Sai_Gon";
        ZoneId userZone = ZoneId.of(timeZone);
        String currentDate = LocalDate.now(userZone).toString();
        // debug helper: nếu message có explicit date thì log ra để dễ trace
        try {
            java.time.LocalDate extracted = DateResolver.resolveDate(message);
            log.info("Chat request contains resolvable date: userId={}, conversationId={}, extractedDate={}, currentDate={}",
                    userId, conversationId, extracted, currentDate);
        } catch (Exception ignored) {
            log.debug("No explicit date extracted from message: {}", message);
        }
        try{
            log.info("Calling AI assistant: userId={}, conversationId={}, currentDate={}, message={}",
                    userId, conversationId, currentDate, message);
            String aiResponse = assistant.chat(conversationId, message, currentDate);

        messageRepository.save(
                Message.builder()
                        .conversation(conversation)
                        .role(MessageRole.ASSISTANT)
                        .content(aiResponse)
                        .createdAt(OffsetDateTime.now())
                        .build()
        );
        return aiResponse;
        }catch (Exception e){
            log.error("AI chat failed: userId={}, conversationId={}, message={}", userId, conversationId, message, e);

            String fallback = "Xin lỗi, hệ thống đang gặp lỗi khi xử lý yêu cầu này. Vui lòng thử lại sau.";

            messageRepository.save(
                    Message.builder()
                            .conversation(conversation)
                            .role(MessageRole.ASSISTANT)
                            .content(fallback)
                            .createdAt(OffsetDateTime.now())
                            .build()
            );

            return fallback;
        }
    }
}
