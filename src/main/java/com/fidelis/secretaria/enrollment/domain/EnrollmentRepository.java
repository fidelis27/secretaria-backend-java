package com.fidelis.secretaria.enrollment.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository {
    Enrollment create(Enrollment enrollment);

    List<Enrollment> findAll();

    List<Enrollment> findVisibleToInstitutions(List<String> institutionIds);

    Optional<Enrollment> findById(String studentId, String enrollmentId);

    Enrollment transfer(String studentId, String enrollmentId, Enrollment destination);

    void suspend(String studentId, String enrollmentId, String reason, Instant suspendedAt);

    void reopen(String studentId, String enrollmentId);
}
