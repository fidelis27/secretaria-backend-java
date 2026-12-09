package com.fidelis.secretaria.enrollment.domain;

public final class EnrollmentExceptions {
    private EnrollmentExceptions() {
    }

    public static class StudentIdRequiredException extends RuntimeException {
        public StudentIdRequiredException() {
            super("student id is required");
        }
    }

    public static class InstitutionIdRequiredException extends RuntimeException {
        public InstitutionIdRequiredException() {
            super("institution id is required");
        }
    }

    public static class EnrollmentIdRequiredException extends RuntimeException {
        public EnrollmentIdRequiredException() {
            super("enrollment id is required");
        }
    }

    public static class SourceEnrollmentNotActiveException extends RuntimeException {
        public SourceEnrollmentNotActiveException() {
            super("source enrollment is not active");
        }
    }

    public static class SuspensionReasonRequiredException extends RuntimeException {
        public SuspensionReasonRequiredException() {
            super("suspension reason is required");
        }
    }

    public static class SuspensionDateRequiredException extends RuntimeException {
        public SuspensionDateRequiredException() {
            super("suspension date is required");
        }
    }

    public static class EnrollmentNotActiveException extends RuntimeException {
        public EnrollmentNotActiveException() {
            super("enrollment is not active");
        }
    }

    public static class EnrollmentNotSuspendedException extends RuntimeException {
        public EnrollmentNotSuspendedException() {
            super("enrollment is not suspended");
        }
    }

    public static class EnrollmentNotFoundException extends RuntimeException {
        public EnrollmentNotFoundException() {
            super("enrollment not found");
        }
    }
}
