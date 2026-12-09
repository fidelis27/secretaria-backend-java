package com.fidelis.secretaria.student.domain;

public class StudentInstitutionRequiredException extends RuntimeException {
    public StudentInstitutionRequiredException() {
        super("student institution id is required");
    }
}
