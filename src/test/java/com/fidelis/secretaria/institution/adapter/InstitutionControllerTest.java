package com.fidelis.secretaria.institution.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.fidelis.secretaria.institution.application.InstitutionService;
import com.fidelis.secretaria.institution.domain.Institution;
import com.fidelis.secretaria.security.LocalUserPrincipal;
import com.fidelis.secretaria.event.application.EventService;

class InstitutionControllerTest {
    private final InstitutionService institutionService =
            org.mockito.Mockito.mock(InstitutionService.class);
    private final EventService eventService =
            org.mockito.Mockito.mock(EventService.class);
    private final InstitutionController controller =
            new InstitutionController(institutionService, eventService);

    @Test
    void superAdminListsAllInstitutions() {
        LocalUserPrincipal user = user(true);
        List<Institution> institutions = List.of(
                new Institution("institution-1", "Fatec", "", "active"));
        when(institutionService.listAll()).thenReturn(institutions);

        assertEquals(institutions, controller.list(user));
        verify(institutionService).listAll();
        verify(institutionService, never()).listVisibleToUser(user.id());
    }

    @Test
    void otherUsersOnlyListInstitutionsWithinTheirMembershipScope() {
        LocalUserPrincipal user = user(false);
        List<Institution> institutions = List.of(
                new Institution("institution-1", "Fatec", "", "active"));
        when(institutionService.listVisibleToUser(user.id())).thenReturn(institutions);

        assertEquals(institutions, controller.list(user));
        verify(institutionService).listVisibleToUser(user.id());
        verify(institutionService, never()).listAll();
    }

    @Test
    void onlySuperAdminCanCreateInstitutions() {
        assertThrows(
                InstitutionForbiddenException.class,
                () -> controller.create(user(false), new InstitutionController.CreateInstitutionRequest(
                        "Fatec", "123")));

        verify(institutionService, never()).create("Fatec", "123");
    }

    @Test
    void superAdminCanCreateInstitution() {
        Institution institution = new Institution("institution-1", "Fatec", "123", "active");
        when(institutionService.create("Fatec", "123")).thenReturn(institution);

        assertEquals(
                institution,
                controller.create(user(true), new InstitutionController.CreateInstitutionRequest("Fatec", "123")));
        verify(eventService).publishBestEffort(
                "INSTITUTION_CREATED",
                "backend.institution",
                null,
                List.of("institution-1"),
                institution);
    }

    private static LocalUserPrincipal user(boolean superAdmin) {
        return new LocalUserPrincipal("user-1", "Ana", "ana@example.com", "subject-1", "active", superAdmin);
    }
}
