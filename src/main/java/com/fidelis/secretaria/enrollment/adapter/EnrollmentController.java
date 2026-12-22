package com.fidelis.secretaria.enrollment.adapter;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.fidelis.secretaria.enrollment.application.EnrollmentService;
import com.fidelis.secretaria.enrollment.domain.Enrollment;
import com.fidelis.secretaria.enrollment.domain.EnrollmentExceptions.*;
import com.fidelis.secretaria.institution.application.InstitutionAccessService;
import com.fidelis.secretaria.institution.adapter.InstitutionForbiddenException;
import com.fidelis.secretaria.security.LocalUserPrincipal;
import com.fidelis.secretaria.event.application.EventService;

@RestController
public class EnrollmentController {
    private final EnrollmentService enrollmentService;
    private final InstitutionAccessService institutionAccessService;
    private final EventService eventService;

    public EnrollmentController(
            EnrollmentService enrollmentService,
            InstitutionAccessService institutionAccessService) {
        this(enrollmentService, institutionAccessService, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public EnrollmentController(
            EnrollmentService enrollmentService,
            InstitutionAccessService institutionAccessService,
            EventService eventService) {
        this.enrollmentService = enrollmentService;
        this.institutionAccessService = institutionAccessService;
        this.eventService = eventService;
    }

    @GetMapping("/enrollments")
    public List<Enrollment> list(@AuthenticationPrincipal LocalUserPrincipal user) {
        if (user.superAdmin()) {
            return enrollmentService.listAll();
        }
        return enrollmentService.listVisibleToInstitutions(
                institutionAccessService.visibleInstitutionIds(user));
    }

    @PostMapping("/enrollments")
    public ResponseEntity<Enrollment> create(
            @AuthenticationPrincipal LocalUserPrincipal user,
            @RequestBody CreateEnrollmentRequest request) {
        if (!institutionAccessService.canEdit(user, request.institutionId())) {
            throw new InstitutionForbiddenException();
        }
        Enrollment created = enrollmentService.create(request.studentId(), request.institutionId());
        publish("ENROLLMENT_CREATED", "backend.enrollment",
                List.of(created.institutionId()), created);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/students/{studentId}/enrollments/{enrollmentId}/transfer")
    public ResponseEntity<Enrollment> transfer(
            @AuthenticationPrincipal LocalUserPrincipal user,
            @PathVariable String studentId,
            @PathVariable String enrollmentId,
            @RequestBody TransferEnrollmentRequest request) {
        Enrollment existing = enrollmentService.findById(studentId, enrollmentId)
                .orElseThrow(EnrollmentNotFoundException::new);
        if (!institutionAccessService.canEdit(user, existing.institutionId())
                || !institutionAccessService.canEdit(user, request.institutionId())) {
            throw new InstitutionForbiddenException();
        }
        Enrollment destination = enrollmentService.transfer(
                studentId, enrollmentId, request.institutionId());
        publish("STUDENT_TRANSFERRED", "backend.enrollment",
                List.of(existing.institutionId(), destination.institutionId()),
                java.util.Map.of(
                        "studentId", studentId,
                        "sourceEnrollment", enrollmentId,
                        "destinationEnrollment", destination.id(),
                        "institutionId", destination.institutionId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(destination);
    }

    @PostMapping("/students/{studentId}/enrollments/{enrollmentId}/suspend")
    public ResponseEntity<StatusResponse> suspend(
            @AuthenticationPrincipal LocalUserPrincipal user,
            @PathVariable String studentId,
            @PathVariable String enrollmentId,
            @RequestBody SuspendEnrollmentRequest request) {
        Enrollment existing = enrollmentService.findById(studentId, enrollmentId)
                .orElseThrow(EnrollmentNotFoundException::new);
        if (!institutionAccessService.canEdit(user, existing.institutionId())) {
            throw new InstitutionForbiddenException();
        }
        Instant suspendedAt;
        try {
            suspendedAt = Instant.parse(request.date());
        } catch (RuntimeException exception) {
            throw new InvalidSuspensionDateException();
        }
        enrollmentService.suspend(studentId, enrollmentId, request.reason(), suspendedAt);
        publish("ENROLLMENT_SUSPENDED", "backend.enrollment",
                List.of(existing.institutionId()),
                java.util.Map.of(
                        "studentId", studentId,
                        "enrollmentId", enrollmentId,
                        "reason", request.reason(),
                        "date", request.date()));
        return ResponseEntity.ok(new StatusResponse("suspended"));
    }

    @PostMapping("/students/{studentId}/enrollments/{enrollmentId}/reopen")
    public ResponseEntity<StatusResponse> reopen(
            @AuthenticationPrincipal LocalUserPrincipal user,
            @PathVariable String studentId,
            @PathVariable String enrollmentId) {
        Enrollment existing = enrollmentService.findById(studentId, enrollmentId)
                .orElseThrow(EnrollmentNotFoundException::new);
        if (!institutionAccessService.canEdit(user, existing.institutionId())) {
            throw new InstitutionForbiddenException();
        }
        enrollmentService.reopen(studentId, enrollmentId);
        publish("ENROLLMENT_REOPENED", "backend.enrollment",
                List.of(existing.institutionId()),
                java.util.Map.of("studentId", studentId, "enrollmentId", enrollmentId));
        return ResponseEntity.ok(new StatusResponse("active"));
    }

    public record CreateEnrollmentRequest(String studentId, String institutionId) {
    }

    public record TransferEnrollmentRequest(String institutionId) {
    }

    public record SuspendEnrollmentRequest(String reason, String date) {
    }

    public record StatusResponse(String status) {
    }

    public static class InvalidSuspensionDateException extends RuntimeException {
        public InvalidSuspensionDateException() {
            super("date must be RFC3339");
        }
    }

    private void publish(String type, String source, List<String> institutionIds, Object payload) {
        if (eventService != null) {
            eventService.publishBestEffort(type, source, null, institutionIds, payload);
        }
    }
}
