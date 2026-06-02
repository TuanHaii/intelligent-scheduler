package com.example.intelligent_scheduler.presentation.controller;


import com.example.intelligent_scheduler.application.chat.service.ChatService;
import com.example.intelligent_scheduler.presentation.common.dto.ApiResponse;
import com.example.intelligent_scheduler.application.chat.dto.request.ChatRequest;
import com.example.intelligent_scheduler.application.chat.dto.response.ChatResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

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


    @PostMapping("/{conversationId}")
    public ResponseEntity<ApiResponse<ChatResponse>> ask(@PathVariable Long conversationId , @Valid @RequestBody ChatRequest chatRequest, @AuthenticationPrincipal Jwt jwt){
        UUID userId = getUserId(jwt);
        String answer = chatService.chat(userId,conversationId,chatRequest.message());
         ChatResponse data = new ChatResponse(answer, conversationId);
        return ResponseEntity.ok(ApiResponse.success(data));
    }
}
