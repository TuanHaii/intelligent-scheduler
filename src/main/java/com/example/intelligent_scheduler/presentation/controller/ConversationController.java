package com.example.intelligent_scheduler.presentation.controller;


import com.example.intelligent_scheduler.application.chat.dto.response.ConversationDetailResponse;
import com.example.intelligent_scheduler.application.chat.service.ConversationService;
import com.example.intelligent_scheduler.domain.entity.Conversation;
import com.example.intelligent_scheduler.presentation.common.dto.ApiResponse;
import com.example.intelligent_scheduler.application.chat.dto.request.CreateConversationRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/conversations")
public class ConversationController {
    private final ConversationService conversationService;
    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }
    private UUID getUserId(Jwt jwt){
        return UUID.fromString(jwt.getClaimAsString("sub"));
    }

    // API tao phien chat moi
    @PostMapping
    public ResponseEntity<ApiResponse<Conversation>> createConversation(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody(required = false)CreateConversationRequest request) {
        UUID userId = getUserId(jwt);
        String title = (request != null) ? request.title() : null ;
        Conversation conversation = conversationService.createConversation(userId, title);
        return ResponseEntity.ok(ApiResponse.success(conversation));
    }

    // API lay danh sach cac phien chat cua user
    @GetMapping
    public ResponseEntity<ApiResponse<List<Conversation>>> getConversations(
        @AuthenticationPrincipal Jwt jwt
    )
    {
        UUID userId = getUserId(jwt);
       List<Conversation> conversation = conversationService.getConversationsByUserId(userId);
        return ResponseEntity.ok(ApiResponse.success(conversation));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ConversationDetailResponse>
    getConversationById(@PathVariable Long id,
                        @AuthenticationPrincipal  Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(
                conversationService.getConversationById(userId, id)
        );
    }
}
