package com.fidelis.secretaria.event.adapter;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fidelis.secretaria.event.application.EventService;
import com.fidelis.secretaria.event.domain.DomainEvent;
import com.fidelis.secretaria.institution.application.InstitutionAccessService;
import com.fidelis.secretaria.security.LocalUserPrincipal;

@RestController
public class EventHistoryController {
    private final EventService eventService;
    private final InstitutionAccessService institutionAccessService;

    public EventHistoryController(
            EventService eventService,
            InstitutionAccessService institutionAccessService) {
        this.eventService = eventService;
        this.institutionAccessService = institutionAccessService;
    }

    @GetMapping("/events/history")
    public List<DomainEvent> history(
            @AuthenticationPrincipal LocalUserPrincipal user,
            @RequestParam(name = "limit", required = false, defaultValue = "30") int limit) {
        if (user.superAdmin()) {
            return eventService.history(limit);
        }
        return eventService.historyVisibleToInstitutions(
                institutionAccessService.visibleInstitutionIds(user),
                limit);
    }
}
