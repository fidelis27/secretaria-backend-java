package com.fidelis.secretaria.security;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RateLimitFilter extends OncePerRequestFilter {
    private final int requestsPerMinute;
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    public RateLimitFilter(
            @Value("${rate.limit.per-minute:120}") int requestsPerMinute) {
        if (requestsPerMinute < 1) {
            throw new IllegalArgumentException(
                    "RATE_LIMIT_PER_MINUTE must be greater than zero");
        }
        this.requestsPerMinute = requestsPerMinute;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        if (!isRateLimitedRequest(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        String key = key(request);
        AllowResult result = buckets.computeIfAbsent(
                key,
                ignored -> new Bucket(requestsPerMinute, Instant.now()))
                .allow(requestsPerMinute);
        if (!result.allowed()) {
            long retrySeconds = Math.max(1, (long) Math.ceil(result.retrySeconds()));
            response.setHeader("Retry-After", String.valueOf(retrySeconds));
            response.setStatus(429);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"limite de requisicoes excedido\"}");
            return;
        }
        filterChain.doFilter(request, response);
    }

    private static boolean isRateLimitedRequest(HttpServletRequest request) {
        String method = request.getMethod();
        return "POST".equals(method) || "PATCH".equals(method) || "DELETE".equals(method)
                || "/events".equals(request.getServletPath());
    }

    private static String key(HttpServletRequest request) {
        var authentication = org.springframework.security.core.context.SecurityContextHolder
                .getContext()
                .getAuthentication();
        if (authentication != null
                && authentication.getPrincipal() instanceof LocalUserPrincipal user) {
            return "user:" + user.id();
        }
        String remoteAddress = request.getRemoteAddr();
        return "ip:" + (remoteAddress == null ? "unknown" : remoteAddress);
    }

    private record AllowResult(boolean allowed, double retrySeconds) {
    }

    private static final class Bucket {
        private double tokens;
        private Instant last;

        private Bucket(int requestsPerMinute, Instant now) {
            this.tokens = requestsPerMinute;
            this.last = now;
        }

        private synchronized AllowResult allow(int requestsPerMinute) {
            Instant now = Instant.now();
            double refillRate = requestsPerMinute / 60.0;
            double elapsed = Math.max(0, (now.toEpochMilli() - last.toEpochMilli()) / 1000.0);
            tokens = Math.min(requestsPerMinute, tokens + elapsed * refillRate);
            last = now;
            if (tokens >= 1) {
                tokens -= 1;
                return new AllowResult(true, 0);
            }
            return new AllowResult(false, (1 - tokens) / refillRate);
        }
    }
}
