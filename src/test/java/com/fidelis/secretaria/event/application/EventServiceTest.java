package com.fidelis.secretaria.event.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fidelis.secretaria.event.domain.EventRepository;

class EventServiceTest {
    @Test
    void normalizesHistoryLimit() {
        EventRepository repository = org.mockito.Mockito.mock(EventRepository.class);
        EventBus bus = org.mockito.Mockito.mock(EventBus.class);
        EventService service = new EventService(repository, bus, new ObjectMapper());

        service.history(0);
        service.history(101);
        service.historyVisibleToInstitutions(List.of("institution-1"), 0);

        verify(repository, times(2)).findAll(30);
        verify(repository).findVisibleToInstitutions(List.of("institution-1"), 30);
    }

    @Test
    void keepsLimitsWithinSupportedRange() {
        EventRepository repository = org.mockito.Mockito.mock(EventRepository.class);
        EventBus bus = org.mockito.Mockito.mock(EventBus.class);
        EventService service = new EventService(repository, bus, new ObjectMapper());

        service.history(100);

        verify(repository).findAll(100);
    }
}
