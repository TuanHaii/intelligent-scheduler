package com.example.intelligent_scheduler.infrastructure.ai.config;

import com.example.intelligent_scheduler.infrastructure.ai.GeminiAssistant;
import com.example.intelligent_scheduler.infrastructure.ai.ScheduleTool;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServiceContext;
import dev.langchain4j.service.AiServices;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {
    @Bean
    public ChatLanguageModel geminiChatLanguageModel
        (   @Value("${spring.ai.gemini.api-key}") String apiKey,
            @Value("${spring.ai.gemini.base-url}") String baseUrl,
            @Value("${spring.ai.gemini.model}") String modelName){
            return OpenAiChatModel.builder()
                    .apiKey(apiKey)
                    .baseUrl(baseUrl)
                    .modelName(modelName)
                    .temperature(0.2)
                    .logRequests(true)
                    .logResponses(true)
                    .build();
        }

    @Bean
    public GeminiAssistant geminiAssistant(ChatLanguageModel ChatLanguageModel, ScheduleTool scheduleTool, ChatLanguageModel chatLanguageModel){
        return AiServices.builder(GeminiAssistant.class)
                .chatLanguageModel(chatLanguageModel)
                // tự động nhớ 20 tin nhắn gần nhất cho mỗi cuộc hội thoại, lưu trữ trong RAM (có thể thay bằng DB nếu cần)
                .chatMemoryProvider(memoryId -> MessageWindowChatMemory.withMaxMessages(20))
                .tools(scheduleTool)
                .build();
    }
}
