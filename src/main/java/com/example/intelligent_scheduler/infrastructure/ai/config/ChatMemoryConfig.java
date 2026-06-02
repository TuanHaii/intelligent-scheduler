package com.example.intelligent_scheduler.infrastructure.ai.config;

import com.example.intelligent_scheduler.domain.entity.Message;
import com.example.intelligent_scheduler.domain.enums.MessageRole;
import com.example.intelligent_scheduler.infrastructure.repository.MessageRepository;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Configuration
public class ChatMemoryConfig {
    @Bean
    public ChatMemoryProvider chatMemoryProvider(MessageRepository messageRepository) {
        ConcurrentHashMap<Object, ChatMemory> cache = new ConcurrentHashMap<>();
        return memoryId -> cache.computeIfAbsent(memoryId, id ->{
           // Tạo memory Ram cho đúng conversaiton
        ChatMemory chatMemory = MessageWindowChatMemory.withMaxMessages(20);

        // seed tu db để restore conversation
            Long conversationId = (Long) id;
            List<Message> history = messageRepository.findByConversationIdOrderByIdAsc(conversationId);
            for(Message message : history) {
                if(message.getRole() == MessageRole.USER) {
                    chatMemory.add(UserMessage.from(message.getContent()));
                } else if(message.getRole() == MessageRole.ASSISTANT) {
                    chatMemory.add(AiMessage.from(message.getContent()));
                }
                else {
                    chatMemory.add(SystemMessage.from(message.getContent()));
                }
            }
            return chatMemory;
        });
    }
}
