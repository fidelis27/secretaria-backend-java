package com.fidelis.secretaria.enrollment.domain;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record Enrollment(
        String id,
        String studentId,
        String institutionId,
        String status,
        String suspensionReason,
        Instant suspendedAt) {
    public static Enrollment create(String studentId, String institutionId) {
        String normalizedStudentId = studentId == null ? "" : studentId.trim();
        if (normalizedStudentId.isEmpty()) {
            throw new EnrollmentExceptions.StudentIdRequiredException();
        }
        String normalizedInstitutionId = institutionId == null ? "" : institutionId.trim();
        if (normalizedInstitutionId.isEmpty()) {
            throw new EnrollmentExceptions.InstitutionIdRequiredException();
        }
        return new Enrollment(UUID.randomUUID().toString().replace("-", ""), normalizedStudentId,
                normalizedInstitutionId, "active", null, null);
    }

    public Enrollment suspended(String reason, Instant suspendedAt) {
        return new Enrollment(id, studentId, institutionId, "suspended", reason, suspendedAt);
    }

    public Enrollment reopened() {
        return new Enrollment(id, studentId, institutionId, "active", null, null);
    }

    public Enrollment transferred() {
        return new Enrollment(id, studentId, institutionId, "transferred", suspensionReason, suspendedAt);
    }
}
