package com.basics.webrtc_server.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

import com.basics.webrtc_server.webrtc.WebRTCSignalingHandler;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final WebRTCSignalingHandler handler;

    public WebSocketConfig(WebRTCSignalingHandler handler) {
        this.handler = handler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {

        registry.addHandler(handler, "/ws/webrtc")
                .setAllowedOrigins("http://localhost:8080");

    }
}

/*
This registers a WebSocket endpoint at:
text

ws://localhost:8080/signal

*/