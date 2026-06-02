package com.example.intelligent_scheduler.infrastructure.ai.config;

import com.example.intelligent_scheduler.infrastructure.ai.assistant.SchedulerAssistant;
import com.example.intelligent_scheduler.infrastructure.ai.tools.ScheduleTools;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import dev.langchain4j.service.AiServices;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class AiConfig {
    @Bean
    public ChatLanguageModel geminiChatLanguageModel
        (   @Value("${app.ai.gemini.api-key}") String apiKey,
//            @Value("${app.ai.gemini.base-url}") String baseUrl,
            @Value("${app.ai.gemini.model}") String modelName){

            System.out.println("🚀 Đang khởi tạo Native Gemini AI...");
            return GoogleAiGeminiChatModel.builder()
                    .apiKey(apiKey)
                    .modelName(modelName)
                    .timeout(Duration.ofSeconds(60))
                    .temperature(0.2)
                    .logRequestsAndResponses(true)
                    .build();
        }

    @Bean
    public SchedulerAssistant schedulerAssistant(ChatLanguageModel model, ScheduleTools scheduleTool, ChatMemoryProvider chatMemoryProvider){
        try{

            return AiServices.builder(SchedulerAssistant.class)
                    .chatLanguageModel(model)
                    .tools(scheduleTool)
                    .chatMemoryProvider(chatMemoryProvider)
                    .build();
        }catch (Exception e){
            System.err.println("❌ Limit quota: " + e.getMessage());
            throw e;
        }
    }
}
