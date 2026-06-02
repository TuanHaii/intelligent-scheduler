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

        if (accessor == null) {
            log.warn("[WS] Cannot get StompHeaderAccessor from message, skipping interceptor");
            return message;
        }

        StompCommand command = accessor.getCommand();
        log.debug("[WS] Intercepted STOMP command: {}", command);

        if (StompCommand.CONNECT.equals(command)) {
            log.info("[WS] STOMP CONNECT received from sessionId={}", accessor.getSessionId());
            // Client sẽ gửi header: Authorization: Bearer <token>
            List<String> authHeaders = accessor.getNativeHeader("Authorization");
            if (authHeaders == null || authHeaders.isEmpty()) {
                log.warn("[WS] Missing Authorization header in CONNECT from sessionId={}", accessor.getSessionId());
                throw new MessagingException("Missing Authorization header");
            }
            log.debug("[WS] Authorization headers: {}", authHeaders);

            String token = authHeaders.getFirst().replace("Bearer ", "").trim();
            try {
                Jwt jwt = jwtDecoder.decode(token);
                UUID userId = UUID.fromString(jwt.getSubject());

                accessor.setUser(new StompPrincipal(userId.toString()));
                log.info("[WS] JWT OK, userId={}, sessionId={}", userId, accessor.getSessionId());
                log.info("[WS] Principal set for STOMP session, name={}", userId);
            } catch (Exception e) {
                log.error("[WS] Failed to authenticate STOMP CONNECT for sessionId={}: {}", accessor.getSessionId(), e.getMessage(), e);
                throw new MessagingException("Invalid JWT", e);
            }
        } else if (StompCommand.SUBSCRIBE.equals(command)) {
            String destination = accessor.getDestination();
            Principal principal = accessor.getUser();
            log.info("[WS] STOMP SUBSCRIBE: sessionId={}, user={}, destination={}",
                    accessor.getSessionId(), principal != null ? principal.getName() : "anonymous", destination);
        } else if (StompCommand.DISCONNECT.equals(command)) {
            Principal principal = accessor.getUser();
            log.info("[WS] STOMP DISCONNECT: sessionId={}, user={}",
                    accessor.getSessionId(), principal != null ? principal.getName() : "anonymous");
        } else if (StompCommand.SEND.equals(command)) {
            String destination = accessor.getDestination();
            Principal principal = accessor.getUser();
            log.debug("[WS] STOMP SEND: sessionId={}, user={}, destination={}",
                    accessor.getSessionId(), principal != null ? principal.getName() : "anonymous", destination);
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