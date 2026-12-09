package com.fidelis.secretaria.enrollment.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.fidelis.secretaria.enrollment.domain.Enrollment;
import com.fidelis.secretaria.enrollment.domain.EnrollmentExceptions.*;
import com.fidelis.secretaria.enrollment.domain.EnrollmentRepository;

@Service
public class EnrollmentService {
    private final EnrollmentRepository repository;

    public EnrollmentService(EnrollmentRepository repository) {
        this.repository = repository;
    }

    public Enrollment create(String studentId, String institutionId) {
        return repository.create(Enrollment.create(studentId, institutionId));
    }

    public List<Enrollment> listAll() {
        return repository.findAll();
    }

    public List<Enrollment> listVisibleToInstitutions(List<String> institutionIds) {
        return repository.findVisibleToInstitutions(institutionIds);
    }

    public Optional<Enrollment> findById(String studentId, String enrollmentId) {
        return repository.findById(studentId, enrollmentId);
    }

    public Enrollment transfer(String studentId, String enrollmentId, String institutionId) {
        validateTransfer(studentId, enrollmentId, institutionId);
        Enrollment destination = Enrollment.create(studentId, institutionId);
        return repository.transfer(studentId, enrollmentId, destination);
    }

    public void suspend(String studentId, String enrollmentId, String reason, Instant suspendedAt) {
        if (blank(studentId)) {
            throw new StudentIdRequiredException();
        }
        if (blank(enrollmentId)) {
            throw new EnrollmentIdRequiredException();
        }
        if (blank(reason)) {
            throw new SuspensionReasonRequiredException();
        }
        if (suspendedAt == null) {
            throw new SuspensionDateRequiredException();
        }
        repository.suspend(studentId, enrollmentId, reason.trim(), suspendedAt);
    }

    public void reopen(String studentId, String enrollmentId) {
        if (blank(studentId)) {
            throw new StudentIdRequiredException();
        }
        if (blank(enrollmentId)) {
            throw new EnrollmentIdRequiredException();
        }
        repository.reopen(studentId, enrollmentId);
    }

    private static void validateTransfer(String studentId, String enrollmentId, String institutionId) {
        if (blank(studentId)) {
            throw new StudentIdRequiredException();
        }
        if (blank(enrollmentId)) {
            throw new EnrollmentIdRequiredException();
        }
        if (blank(institutionId)) {
            throw new InstitutionIdRequiredException();
        }
    }

    private static boolean blank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
