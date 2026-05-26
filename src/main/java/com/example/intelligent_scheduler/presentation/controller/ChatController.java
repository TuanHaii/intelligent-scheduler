package com.example.intelligent_scheduler.presentation.controller;


import com.example.intelligent_scheduler.application.chat.service.ChatService;
import com.example.intelligent_scheduler.presentation.common.dto.ApiResponse;
import com.example.intelligent_scheduler.application.chat.dto.request.ChatRequest;
import com.example.intelligent_scheduler.application.chat.dto.response.ChatResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {

    private final ChatService chatService;
    private UUID getUserId(Jwt jwt){
        return UUID.fromString(jwt.getClaimAsString("sub"));
    }

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/ask")
    public ResponseEntity<ApiResponse<ChatResponse>> chatWithAI(@AuthenticationPrincipal Jwt jwt, @RequestBody ChatRequest chatRequest){
        String aiReply = chatService.processUserMessage(chatRequest.conversationId(), chatRequest.message());
        ChatResponse chatResponse = new ChatResponse(aiReply);
        return ResponseEntity.ok(ApiResponse.success(chatResponse));
    }
}
