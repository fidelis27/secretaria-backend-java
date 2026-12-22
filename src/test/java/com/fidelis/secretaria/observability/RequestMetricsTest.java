package com.fidelis.secretaria.observability;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RequestMetricsTest {
    @Test
    void tracksTotalsErrorsAndInFlightRequests() {
        RequestMetrics metrics = new RequestMetrics();

        metrics.started();
        assertEquals(1, metrics.inFlight());
        metrics.completed(200);

        metrics.started();
        metrics.completed(503);

        assertEquals(2, metrics.totalRequests());
        assertEquals(1, metrics.serverErrors());
        assertEquals(0, metrics.inFlight());
    }
}
