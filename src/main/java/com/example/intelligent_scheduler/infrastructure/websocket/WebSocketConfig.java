package com.example.intelligent_scheduler.infrastructure.websocket;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.*;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
@Slf4j
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @PostConstruct
    public void init() {
        log.info("[WS] WebSocketConfig initialized");
    }
    private final WsAuthChannelInterceptor wsAuthChannelInterceptor;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        log.debug("[WS] Registering STOMP endpoint: /ws");
        // Client connect ws://host/ws
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*");
        log.info("[WS] STOMP endpoint /ws registered with allowedOriginPatterns=*");

    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        log.debug("[WS] Configuring message broker");
        registry.enableSimpleBroker("/queue");
        registry.setUserDestinationPrefix("/user");
        registry.setApplicationDestinationPrefixes("/app");
        log.info("[WS] Message broker configured: simpleBroker=/queue, userPrefix=/user, appPrefix=/app");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        log.debug("[WS] Configuring inbound channel with auth interceptor");
        // Interceptor để đọc JWT ở CONNECT và gán Principal = userId
        registration.interceptors(wsAuthChannelInterceptor);
        log.info("[WS] Inbound channel configured with WsAuthChannelInterceptor");
    }
}
