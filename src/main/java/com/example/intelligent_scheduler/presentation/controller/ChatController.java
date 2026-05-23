package com.example.intelligent_scheduler.presentation.controller;


import com.example.intelligent_scheduler.application.chat.service.ChatService;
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
    public String askAI(@AuthenticationPrincipal Jwt jwt, @RequestBody String message) {
        // lay userID
        UUID userId = getUserId(jwt);
        // nem xuong service xu ly
        return chatService.processUserMessage(userId, message);
    }
}
