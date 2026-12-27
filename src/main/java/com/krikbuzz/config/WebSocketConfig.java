package com.krikbuzz.config;

import com.krikbuzz.ws.MatchSocketHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {
    private final MatchSocketHandler handler;
    private final String[] origins;

    public WebSocketConfig(MatchSocketHandler handler, @Value("${app.cors-origins}") String origins) {
        this.handler = handler;
        this.origins = origins.split(",");
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/ws").setAllowedOrigins(origins);
    }
}
