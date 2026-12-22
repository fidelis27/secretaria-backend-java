package com.fidelis.secretaria.event.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

class DomainEventTest {
    @Test
    void createsEventAndNormalizesCorrelationAndInstitutions() {
        DomainEvent event = DomainEvent.create(
                " STUDENT_CREATED ",
                " backend.student ",
                " ",
                List.of(" institution-1 ", "", "institution-1"),
                new TestPayload("Ana"),
                new ObjectMapper());

        assertEquals("STUDENT_CREATED", event.type());
        assertEquals("backend.student", event.source());
        assertEquals(List.of("institution-1"), event.institutionIds());
        assertFalse(event.correlationId().isBlank());
        assertEquals("Ana", event.payload().get("name").asText());
    }

    private record TestPayload(String name) {
    }
}
