package com.fidelis.secretaria.event.application;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fidelis.secretaria.event.domain.DomainEvent;
import com.fidelis.secretaria.event.domain.EventRepository;

@Service
public class EventService {
    private static final Logger log = LoggerFactory.getLogger(EventService.class);

    private final EventRepository repository;
    private final EventBus eventBus;
    private final ObjectMapper objectMapper;

    public EventService(
            EventRepository repository,
            EventBus eventBus,
            ObjectMapper objectMapper) {
        this.repository = repository;
        this.eventBus = eventBus;
        this.objectMapper = objectMapper;
    }

    public void publishBestEffort(
            String type,
            String source,
            String correlationId,
            List<String> institutionIds,
            Object payload) {
        try {
            DomainEvent event = DomainEvent.create(
                    type, source, correlationId, institutionIds, payload, objectMapper);
            repository.save(event);
            eventBus.publish(event);
        } catch (RuntimeException exception) {
            log.error("Failed to publish domain event after successful write",
                    exception);
        }
    }

    public List<DomainEvent> history(int limit) {
        return repository.findAll(normalizeLimit(limit));
    }

    public List<DomainEvent> historyVisibleToInstitutions(
            List<String> institutionIds,
            int limit) {
        return repository.findVisibleToInstitutions(
                institutionIds,
                normalizeLimit(limit));
    }

    public void publish(DomainEvent event) {
        repository.save(event);
        eventBus.publish(event);
    }

    private static int normalizeLimit(int limit) {
        return limit < 1 || limit > 100 ? 30 : limit;
    }
}
