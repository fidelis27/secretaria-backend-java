package com.fidelis.secretaria.event.domain;

import java.util.List;

public interface EventRepository {
    void save(DomainEvent event);

    List<DomainEvent> findAll(int limit);

    List<DomainEvent> findVisibleToInstitutions(List<String> institutionIds, int limit);
}
