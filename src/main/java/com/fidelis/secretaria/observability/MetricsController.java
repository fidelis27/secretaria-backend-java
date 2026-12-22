package com.fidelis.secretaria.observability;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fidelis.secretaria.security.LocalUserPrincipal;

@RestController
public class MetricsController {
    private final RequestMetrics metrics;

    public MetricsController(RequestMetrics metrics) {
        this.metrics = metrics;
    }

    @GetMapping(value = "/metrics", produces = "text/plain;version=0.0.4")
    public String metrics(@AuthenticationPrincipal LocalUserPrincipal user) {
        if (!user.superAdmin()) {
            throw new org.springframework.security.access.AccessDeniedException("forbidden");
        }
        return "http_requests_total " + metrics.totalRequests() + "\n"
                + "http_requests_5xx_total " + metrics.serverErrors() + "\n"
                + "http_requests_in_flight " + metrics.inFlight() + "\n";
    }
}
