package com.fidelis.secretaria.observability;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Component;

@Component
public class RequestMetrics {
    private final AtomicLong totalRequests = new AtomicLong();
    private final AtomicLong serverErrors = new AtomicLong();
    private final AtomicInteger inFlight = new AtomicInteger();

    public void started() {
        inFlight.incrementAndGet();
    }

    public void completed(int status) {
        inFlight.decrementAndGet();
        totalRequests.incrementAndGet();
        if (status >= 500) {
            serverErrors.incrementAndGet();
        }
    }

    public long totalRequests() {
        return totalRequests.get();
    }

    public long serverErrors() {
        return serverErrors.get();
    }

    public int inFlight() {
        return inFlight.get();
    }
}
