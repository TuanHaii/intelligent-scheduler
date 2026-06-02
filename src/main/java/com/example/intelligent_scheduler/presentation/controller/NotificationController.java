package com.example.intelligent_scheduler.presentation.controller;

import com.example.intelligent_scheduler.domain.entity.Notification;
import com.example.intelligent_scheduler.infrastructure.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationRepository notificationRepository;

    @GetMapping
    public ResponseEntity<List<Notification>> list(
            @RequestParam(defaultValue = "50") int limit,
            JwtAuthenticationToken auth
    ) {
        UUID userId = UUID.fromString(auth.getToken().getSubject());
        return ResponseEntity.ok(notificationRepository.findByUserId(userId, limit));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<Void> markRead(
            @PathVariable Long id,
            JwtAuthenticationToken auth
    ) {
        UUID userId = UUID.fromString(auth.getToken().getSubject());
        boolean ok = notificationRepository.markAsRead(userId, id);
        return ok ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
}
