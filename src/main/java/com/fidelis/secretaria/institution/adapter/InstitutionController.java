package com.fidelis.secretaria.institution.adapter;

import java.util.List;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.fidelis.secretaria.api.DatabaseOperationException;
import com.fidelis.secretaria.institution.application.InstitutionService;
import com.fidelis.secretaria.institution.domain.Institution;
import com.fidelis.secretaria.security.LocalUserPrincipal;
import com.fidelis.secretaria.event.application.EventService;

@RestController
@RequestMapping("/institutions")
public class InstitutionController {
    private final InstitutionService institutionService;
    private final EventService eventService;

    public InstitutionController(InstitutionService institutionService) {
        this(institutionService, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public InstitutionController(InstitutionService institutionService, EventService eventService) {
        this.institutionService = institutionService;
        this.eventService = eventService;
    }

    @GetMapping
    public List<Institution> list(@AuthenticationPrincipal LocalUserPrincipal user) {
        try {
            if (user.superAdmin()) {
                return institutionService.listAll();
            }
            return institutionService.listVisibleToUser(user.id());
        } catch (DataAccessException exception) {
            throw new DatabaseOperationException("could not list institutions", exception);
        }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Institution create(
            @AuthenticationPrincipal LocalUserPrincipal user,
            @RequestBody CreateInstitutionRequest request) {
        if (!user.superAdmin()) {
            throw new InstitutionForbiddenException();
        }
        try {
            Institution created = institutionService.create(request.name(), request.cnpj());
            if (eventService != null) {
                eventService.publishBestEffort(
                        "INSTITUTION_CREATED",
                        "backend.institution",
                        null,
                        List.of(created.id()),
                        created);
            }
            return created;
        } catch (DataAccessException exception) {
            throw new DatabaseOperationException("could not create institution", exception);
        }
    }

    public record CreateInstitutionRequest(String name, String cnpj) {
    }
}
