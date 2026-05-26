package com.example.intelligent_scheduler.infrastructure.ai;

import com.example.intelligent_scheduler.application.chat.service.ChatService;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.Logger;

@Service
public class LangChainChatServiceImpl implements ChatService {
   private final GeminiAssistant assistant;
   public LangChainChatServiceImpl(GeminiAssistant assistant) {
       this.assistant = assistant;
   }
   //private static final Logger log = (Logger) LoggerFactory.getLogger(LangChainChatServiceImpl.class);

    @Override
    public String processUserMessage(Long conversationId, String message){
       // Lấy ngày giờ thực tế của hệ thống
       String now = LocalDateTime.now()
               .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        try {
            return assistant.chat(conversationId, now, message);
        } catch (Exception e) {
            return "Xin lỗi, hệ thống đang gặp lỗi khi xử lý yêu cầu của bạn. Vui lòng thử lại sau.";
        }
   }
}
