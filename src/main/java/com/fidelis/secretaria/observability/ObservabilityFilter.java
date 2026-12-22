package com.fidelis.secretaria.observability;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

@Component
public class ObservabilityFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(ObservabilityFilter.class);

    private final RequestMetrics metrics;

    public ObservabilityFilter(RequestMetrics metrics) {
        this.metrics = metrics;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        long startedAt = System.nanoTime();
        metrics.started();
        ContentCachingResponseWrapper responseWrapper =
                new ContentCachingResponseWrapper(response);
        try {
            filterChain.doFilter(request, responseWrapper);
        } finally {
            int status = responseWrapper.getStatus();
            responseWrapper.copyBodyToResponse();
            metrics.completed(status);
            log.info(
                    "http_request method={} path={} status={} duration_ms={} correlation_id={}",
                    request.getMethod(),
                    request.getRequestURI(),
                    status,
                    (System.nanoTime() - startedAt) / 1_000_000,
                    request.getHeader("x-correlation-id"));
        }
    }
}
