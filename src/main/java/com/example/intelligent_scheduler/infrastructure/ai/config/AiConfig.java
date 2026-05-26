package com.example.intelligent_scheduler.infrastructure.ai.config;

import com.example.intelligent_scheduler.infrastructure.ai.GeminiAssistant;
import com.example.intelligent_scheduler.infrastructure.ai.ScheduleTool;
import com.example.intelligent_scheduler.infrastructure.ai.memory.PersistentChatMemoryStore;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {
    @Bean
    public ChatLanguageModel geminiChatLanguageModel
        (   @Value("${app.ai.gemini.api-key}") String apiKey,
            @Value("${app.ai.gemini.base-url}") String baseUrl,
            @Value("${app.ai.gemini.model}") String modelName){
            System.out.println("🚀 Đang khởi tạo Native Gemini AI...");
            return OpenAiChatModel.builder()
                    .apiKey(apiKey)
                    .baseUrl(baseUrl)
                    .modelName(modelName)
                    .timeout(java.time.Duration.ofSeconds(60))
                    .temperature(0.2)
                    .logRequests(true)
                    .logResponses(true)
                    .build();
        }

    @Bean
    public GeminiAssistant geminiAssistant(ChatLanguageModel ChatLanguageModel, ScheduleTool scheduleTool, ChatLanguageModel chatLanguageModel
        , PersistentChatMemoryStore chatMemoryStore
    ){
        return AiServices.builder(GeminiAssistant.class)
                .chatLanguageModel(chatLanguageModel)
                //Sử dụng Memory Store trỏ xuống Database
                .chatMemoryProvider(memoryId -> MessageWindowChatMemory.builder()
                        .id(memoryId)
                        .maxMessages(50)
                        .chatMemoryStore(chatMemoryStore)
                        .build()
                )
                .tools(scheduleTool)
                .build();
    }
}
