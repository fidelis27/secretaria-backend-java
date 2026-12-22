package com.fidelis.secretaria.event.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public record DomainEvent(
        String eventId,
        String type,
        int version,
        String source,
        String correlationId,
        List<String> institutionIds,
        Instant occurredAt,
        JsonNode payload) {
    public static DomainEvent create(
            String type,
            String source,
            String correlationId,
            List<String> institutionIds,
            Object payload,
            ObjectMapper objectMapper) {
        String normalizedCorrelationId = correlationId == null ? "" : correlationId.trim();
        if (normalizedCorrelationId.isEmpty()) {
            normalizedCorrelationId = UUID.randomUUID().toString().replace("-", "");
        }
        List<String> normalizedInstitutionIds = cleanInstitutionIds(institutionIds);
        JsonNode encodedPayload;
        try {
            encodedPayload = payload == null
                    ? objectMapper.nullNode()
                    : objectMapper.valueToTree(payload);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("could not encode domain event payload", exception);
        }
        return new DomainEvent(
                UUID.randomUUID().toString().replace("-", ""),
                type == null ? "" : type.trim(),
                1,
                source == null ? "" : source.trim(),
                normalizedCorrelationId,
                normalizedInstitutionIds,
                Instant.now(),
                encodedPayload);
    }

    private static List<String> cleanInstitutionIds(List<String> institutionIds) {
        if (institutionIds == null) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (String institutionId : institutionIds) {
            if (institutionId == null || institutionId.trim().isEmpty()) {
                continue;
            }
            String normalized = institutionId.trim();
            if (!result.contains(normalized)) {
                result.add(normalized);
            }
        }
        return List.copyOf(result);
    }
}
