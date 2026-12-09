package com.fidelis.secretaria.enrollment.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.fidelis.secretaria.enrollment.domain.EnrollmentExceptions.*;

class EnrollmentTest {
    @Test
    void createsActiveEnrollment() {
        Enrollment enrollment = Enrollment.create("student-1", "institution-1");

        assertEquals("student-1", enrollment.studentId());
        assertEquals("institution-1", enrollment.institutionId());
        assertEquals("active", enrollment.status());
        assertEquals(32, enrollment.id().length());
    }

    @Test
    void suspendsAndReopensEnrollment() {
        Instant suspendedAt = Instant.parse("2026-12-09T15:00:00Z");
        Enrollment suspended = Enrollment.create("student-1", "institution-1")
                .suspended("Student is absent", suspendedAt);
        Enrollment reopened = suspended.reopened();

        assertEquals("suspended", suspended.status());
        assertEquals("Student is absent", suspended.suspensionReason());
        assertEquals(suspendedAt, suspended.suspendedAt());
        assertEquals("active", reopened.status());
        assertEquals(null, reopened.suspensionReason());
        assertEquals(null, reopened.suspendedAt());
    }

    @Test
    void rejectsMissingStudent() {
        assertThrows(StudentIdRequiredException.class,
                () -> Enrollment.create(" ", "institution-1"));
    }

    @Test
    void rejectsMissingInstitution() {
        assertThrows(InstitutionIdRequiredException.class,
                () -> Enrollment.create("student-1", " "));
    }
}
