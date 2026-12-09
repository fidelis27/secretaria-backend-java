package com.fidelis.secretaria.student.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.fidelis.secretaria.institution.application.InstitutionAccessService;
import com.fidelis.secretaria.institution.adapter.InstitutionForbiddenException;
import com.fidelis.secretaria.security.LocalUserPrincipal;
import com.fidelis.secretaria.student.application.StudentService;
import com.fidelis.secretaria.student.domain.Student;

class StudentControllerTest {
    private final StudentService service =
            org.mockito.Mockito.mock(StudentService.class);
    private final InstitutionAccessService access =
            org.mockito.Mockito.mock(InstitutionAccessService.class);
    private final StudentController controller = new StudentController(service, access);

    @Test
    void superAdminListsAllStudents() {
        LocalUserPrincipal user = user(true);
        List<Student> students = List.of(
                new Student("student-1", "Ana", "institution-1", "active"));
        when(service.listAll()).thenReturn(students);

        assertEquals(students, controller.list(user));
    }

    @Test
    void nonSuperAdminListsOnlyVisibleInstitutions() {
        LocalUserPrincipal user = user(false);
        when(access.visibleInstitutionIds(user)).thenReturn(List.of("institution-1"));
        when(service.listVisibleToInstitutions(List.of("institution-1")))
                .thenReturn(List.of(new Student("student-1", "Ana", "institution-1", "active")));

        assertEquals(1, controller.list(user).size());
        verify(service).listVisibleToInstitutions(List.of("institution-1"));
    }

    @Test
    void rejectsCreateWithoutInstitutionAdminRole() {
        LocalUserPrincipal user = user(false);
        when(access.canEdit(user, "institution-1")).thenReturn(false);

        assertThrows(InstitutionForbiddenException.class,
                () -> controller.create(user, new StudentController.CreateStudentRequest(
                        "Ana", "institution-1")));
    }

    @Test
    void createsStudentForInstitutionAdmin() {
        LocalUserPrincipal user = user(false);
        when(access.canEdit(user, "institution-1")).thenReturn(true);
        Student created = new Student("student-1", "Ana", "institution-1", "active");
        when(service.create("Ana", "institution-1")).thenReturn(created);

        var response = controller.create(user,
                new StudentController.CreateStudentRequest("Ana", "institution-1"));

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(created, response.getBody());
    }

    private static LocalUserPrincipal user(boolean superAdmin) {
        return new LocalUserPrincipal(
                "user-1", "User", "user@example.com", "subject-1", "active", superAdmin);
    }
}
