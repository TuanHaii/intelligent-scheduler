package com.example.intelligent_scheduler.infrastructure.websocket;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.*;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class WsAuthChannelInterceptor implements ChannelInterceptor {

    private final JwtDecoder jwtDecoder;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {

        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        // Chỉ xử lý lúc CONNECT
        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            log.info("[WS] STOMP CONNECT received");
            // Client sẽ gửi header: Authorization: Bearer <token>
            List<String> authHeaders = accessor.getNativeHeader("Authorization");
            if (authHeaders == null || authHeaders.isEmpty()) {
                throw new MessagingException("Missing Authorization header");
            }
            log.debug("[WS] Authorization headers: {}", authHeaders);

            String token = authHeaders.getFirst().replace("Bearer ", "").trim();
            try {
                Jwt jwt = jwtDecoder.decode(token);
                UUID userId = UUID.fromString(jwt.getSubject());

                accessor.setUser(new StompPrincipal(userId.toString()));
                log.info("[WS] JWT OK, userId={}", userId);
                log.info("[WS] Principal set for STOMP session, name={}", userId);
            } catch (Exception e) {
                log.error("[WS] Failed to authenticate STOMP CONNECT: {}", e.getMessage(), e);
                throw new MessagingException("Invalid JWT", e);
            }
        }
        return message;
    }

    private record StompPrincipal(String name) implements Principal {
        @Override
        public String getName() {
            return name;
        }
    }
}