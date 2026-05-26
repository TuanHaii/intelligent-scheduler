package com.example.intelligent_scheduler.infrastructure.ai.memory;

import com.example.intelligent_scheduler.domain.entity.Conversation;
import com.example.intelligent_scheduler.domain.entity.Message;
import com.example.intelligent_scheduler.domain.enums.MessageRole;
import com.example.intelligent_scheduler.infrastructure.repository.ConversationRepository;
import com.example.intelligent_scheduler.infrastructure.repository.MessageRepository;
import dev.langchain4j.data.message.*;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.example.intelligent_scheduler.domain.enums.MessageRole.USER;


@Component
public class PersistentChatMemoryStore implements ChatMemoryStore {
    private final MessageRepository messageRepository;
    private final ConversationRepository conversationRepository;

    public PersistentChatMemoryStore(final MessageRepository messageRepository, final ConversationRepository conversationRepository) {
        this.messageRepository = messageRepository;
        this.conversationRepository = conversationRepository;
    }

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        Long conversationId = (Long) memoryId;

        List<Message> dbMessages = messageRepository.findByConversationIdOrderByIdAsc(conversationId);
        // dich tu json -> object cho LangChain4j
        return dbMessages.stream()
                .map(message ->
                        ChatMessageDeserializer.messageFromJson(message.getContent())
                )
                .toList();
    }

    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        Long conversationId = (Long) memoryId;
        Conversation conversation = conversationRepository.findById(conversationId).orElseThrow(() -> new RuntimeException("conversation not found"));

        // xoa tin nhắn cũ của session này và lưu nguyên list tin nhắn mới vào database, đảm bảo đồng bộ giữa DB và bộ nhớ của LangChain4j
        //messageRepository.deleteByConversationId(conversationId);
        List<Message> newMessages = messages.stream()
                .map(chatMessage -> Message.builder()
                        .conversation(conversation)
                        .role(mapRole(chatMessage))
                        .content(
                                ChatMessageSerializer.messageToJson(chatMessage)
                        )
                        .build())
                .toList();

        messageRepository.saveAll(newMessages);
    }

    @Override
    public void deleteMessages(Object memoryId) {
        Long conversationId = (Long) memoryId;
        messageRepository.deleteByConversationId(conversationId);
    }

    // method helper
    private MessageRole mapRole(ChatMessage chatMessage) {

        return switch (chatMessage.type()) {

            case USER -> MessageRole.USER;

            case AI -> MessageRole.AI;

            case SYSTEM -> MessageRole.SYSTEM;

            case TOOL_EXECUTION_RESULT ->
                    MessageRole.TOOL_EXECUTION_RESULT;
        };
    }

}
