package com.example.intelligent_scheduler.infrastructure.ai;

import com.example.intelligent_scheduler.application.chat.service.ChatService;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class LangChainChatServiceImpl implements ChatService {
   private final GeminiAssistant assistant;
   public LangChainChatServiceImpl(GeminiAssistant assistant) {
       this.assistant = assistant;
   }

   @Override
    public String processUserMessage(UUID userId, String message){
       // Lấy ngày giờ thực tế của hệ thống
       String now = java.time.LocalDateTime.now()
               .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
       return assistant.chat(userId , now , message);
   }
}
