package com.fidelis.secretaria.enrollment.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.fidelis.secretaria.enrollment.application.EnrollmentService;
import com.fidelis.secretaria.enrollment.domain.Enrollment;
import com.fidelis.secretaria.institution.application.InstitutionAccessService;
import com.fidelis.secretaria.institution.adapter.InstitutionForbiddenException;
import com.fidelis.secretaria.security.LocalUserPrincipal;

class EnrollmentControllerTest {
    private final EnrollmentService service =
            org.mockito.Mockito.mock(EnrollmentService.class);
    private final InstitutionAccessService access =
            org.mockito.Mockito.mock(InstitutionAccessService.class);
    private final EnrollmentController controller =
            new EnrollmentController(service, access);

    @Test
    void transferRequiresEditRightsOnBothInstitutions() {
        LocalUserPrincipal user = user();
        Enrollment existing = new Enrollment(
                "enrollment-1", "student-1", "institution-1", "active", null, null);
        when(service.findById("student-1", "enrollment-1")).thenReturn(Optional.of(existing));
        when(access.canEdit(user, "institution-1")).thenReturn(true);
        when(access.canEdit(user, "institution-2")).thenReturn(false);

        assertThrows(InstitutionForbiddenException.class,
                () -> controller.transfer(
                        user,
                        "student-1",
                        "enrollment-1",
                        new EnrollmentController.TransferEnrollmentRequest("institution-2")));
    }

    @Test
    void suspendsEnrollmentForInstitutionAdmin() {
        LocalUserPrincipal user = user();
        Enrollment existing = new Enrollment(
                "enrollment-1", "student-1", "institution-1", "active", null, null);
        when(service.findById("student-1", "enrollment-1")).thenReturn(Optional.of(existing));
        when(access.canEdit(user, "institution-1")).thenReturn(true);

        var response = controller.suspend(
                user,
                "student-1",
                "enrollment-1",
                new EnrollmentController.SuspendEnrollmentRequest(
                        "Student is absent",
                        "2026-12-09T15:00:00Z"));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("suspended", response.getBody().status());
    }

    @Test
    void rejectsInvalidSuspensionDate() {
        LocalUserPrincipal user = user();
        Enrollment existing = new Enrollment(
                "enrollment-1", "student-1", "institution-1", "active", null, null);
        when(service.findById("student-1", "enrollment-1")).thenReturn(Optional.of(existing));
        when(access.canEdit(user, "institution-1")).thenReturn(true);

        assertThrows(EnrollmentController.InvalidSuspensionDateException.class,
                () -> controller.suspend(
                        user,
                        "student-1",
                        "enrollment-1",
                        new EnrollmentController.SuspendEnrollmentRequest("Absent", "not-a-date")));
    }

    private static LocalUserPrincipal user() {
        return new LocalUserPrincipal(
                "user-1", "User", "user@example.com", "subject-1", "active", false);
    }
}
