package com.fidelis.secretaria.student.adapter;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.fidelis.secretaria.institution.application.InstitutionAccessService;
import com.fidelis.secretaria.security.LocalUserPrincipal;
import com.fidelis.secretaria.student.application.StudentService;
import com.fidelis.secretaria.student.domain.Student;
import com.fidelis.secretaria.event.application.EventService;

@RestController
public class StudentController {
    private final StudentService studentService;
    private final InstitutionAccessService institutionAccessService;
    private final EventService eventService;

    public StudentController(
            StudentService studentService,
            InstitutionAccessService institutionAccessService) {
        this(studentService, institutionAccessService, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public StudentController(
            StudentService studentService,
            InstitutionAccessService institutionAccessService,
            EventService eventService) {
        this.studentService = studentService;
        this.institutionAccessService = institutionAccessService;
        this.eventService = eventService;
    }

    @GetMapping("/students")
    public List<Student> list(@AuthenticationPrincipal LocalUserPrincipal user) {
        if (user.superAdmin()) {
            return studentService.listAll();
        }
        return studentService.listVisibleToInstitutions(
                institutionAccessService.visibleInstitutionIds(user));
    }

    @PostMapping("/students")
    public org.springframework.http.ResponseEntity<Student> create(
            @AuthenticationPrincipal LocalUserPrincipal user,
            @RequestBody CreateStudentRequest request) {
        if (!institutionAccessService.canEdit(user, request.institutionId())) {
            throw new com.fidelis.secretaria.institution.adapter.InstitutionForbiddenException();
        }
        Student created = studentService.create(request.name(), request.institutionId());
        if (eventService != null) {
            eventService.publishBestEffort(
                    "STUDENT_CREATED",
                    "backend.student",
                    null,
                    List.of(created.institutionId()),
                    created);
        }
        return org.springframework.http.ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    public record CreateStudentRequest(String name, String institutionId) {
    }
}
