package com.fidelis.secretaria.event.adapter;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.HandshakeInterceptor;

import com.fidelis.secretaria.institution.application.InstitutionAccessService;
import com.fidelis.secretaria.security.LocalUserPrincipal;

@Configuration
@EnableWebSocket
public class EventWebSocketConfiguration implements WebSocketConfigurer {
    private final EventWebSocketHandler eventWebSocketHandler;
    private final InstitutionAccessService institutionAccessService;
    private final String configuredOrigins;
    private final String appEnv;

    public EventWebSocketConfiguration(
            EventWebSocketHandler eventWebSocketHandler,
            InstitutionAccessService institutionAccessService,
            Environment environment) {
        this.eventWebSocketHandler = eventWebSocketHandler;
        this.institutionAccessService = institutionAccessService;
        this.configuredOrigins = environment.getProperty("cors.origins", "");
        this.appEnv = environment.getProperty("app.env", "development");
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(eventWebSocketHandler, "/events")
                .addInterceptors(new EventHandshakeInterceptor(
                        institutionAccessService,
                        configuredOrigins,
                        appEnv))
                .setAllowedOrigins("*");
    }

    private static class EventHandshakeInterceptor implements HandshakeInterceptor {
        private final InstitutionAccessService institutionAccessService;
        private final String configuredOrigins;
        private final String appEnv;

        private EventHandshakeInterceptor(
                InstitutionAccessService institutionAccessService,
                String configuredOrigins,
                String appEnv) {
            this.institutionAccessService = institutionAccessService;
            this.configuredOrigins = configuredOrigins;
            this.appEnv = appEnv;
        }

        @Override
        public boolean beforeHandshake(
                ServerHttpRequest request,
                ServerHttpResponse response,
                WebSocketHandler wsHandler,
                Map<String, Object> attributes) throws Exception {
            String origin = request.getHeaders().getOrigin();
            if (!isOriginAllowed(origin)) {
                response.setStatusCode(org.springframework.http.HttpStatus.FORBIDDEN);
                return false;
            }
            if (request instanceof org.springframework.http.server.ServletServerHttpRequest servletRequest) {
                String protocol = servletRequest.getServletRequest()
                        .getHeader("Sec-WebSocket-Protocol");
                if (protocol != null) {
                    for (String value : protocol.split(",")) {
                        String candidate = value.trim();
                        if (candidate.startsWith("bearer.") && candidate.length() > "bearer.".length()) {
                            response.getHeaders().set("Sec-WebSocket-Protocol", candidate);
                            break;
                        }
                    }
                }
            }

            LocalUserPrincipal user = null;
            Authentication authentication =
                    SecurityContextHolder.getContext().getAuthentication();
            if (user == null && authentication != null
                    && authentication.getPrincipal() instanceof LocalUserPrincipal principal) {
                user = principal;
            }
            if (user == null) {
                response.setStatusCode(org.springframework.http.HttpStatus.UNAUTHORIZED);
                return false;
            }
            attributes.put("superAdmin", user.superAdmin());
            attributes.put("visibleInstitutionIds",
                    new HashSet<>(institutionAccessService.visibleInstitutionIds(user)));
            return true;
        }

        @Override
        public void afterHandshake(
                ServerHttpRequest request,
                ServerHttpResponse response,
                WebSocketHandler wsHandler,
                Exception exception) {
        }

        private boolean isOriginAllowed(String origin) {
            if (origin == null || origin.isBlank()) {
                return false;
            }
            for (String allowed : Arrays.stream(configuredOrigins.split(","))
                    .map(String::trim)
                    .filter(value -> !value.isEmpty())
                    .toList()) {
                if (allowed.equals(origin)) {
                    return true;
                }
            }
            if ("production".equalsIgnoreCase(appEnv.trim())) {
                return false;
            }
            return origin.matches("https?://(localhost|127\\.0\\.0\\.1):[0-9]+");
        }
    }
}
