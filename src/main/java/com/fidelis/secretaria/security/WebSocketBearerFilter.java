package com.fidelis.secretaria.security;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class WebSocketBearerFilter extends OncePerRequestFilter {
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"/events".equals(request.getServletPath())
                || !"websocket".equalsIgnoreCase(request.getHeader("Upgrade"));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        if (request.getHeader("Authorization") == null) {
            String protocol = request.getHeader("Sec-WebSocket-Protocol");
            if (protocol != null) {
                for (String value : protocol.split(",")) {
                    String candidate = value.trim();
                    if (candidate.startsWith("bearer.") && candidate.length() > "bearer.".length()) {
                        String token = candidate.substring("bearer.".length());
                        HttpServletRequestWrapper wrapped = new HttpServletRequestWrapper(request) {
                            @Override
                            public String getHeader(String name) {
                                if ("Authorization".equalsIgnoreCase(name)) {
                                    return "Bearer " + token;
                                }
                                return super.getHeader(name);
                            }
                        };
                        filterChain.doFilter(wrapped, response);
                        return;
                    }
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}
