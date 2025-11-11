package com.example.chat;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        config.enableSimpleBroker("/topic"); // Messages sent to /topic destinations will be routed to clients subscribed to them.
        config.setApplicationDestinationPrefixes("/app"); // Messages sent by clients to /app destinations will be routed to @MessageMapping methods.
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // This is the endpoint clients will connect to to establish a WebSocket connection.
        // With SockJS fallback options.
        registry.addEndpoint("/chat-websocket").withSockJS();
    }
}