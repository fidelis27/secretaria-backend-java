package com.fidelis.secretaria.student.domain;

public class StudentNameRequiredException extends RuntimeException {
    public StudentNameRequiredException() {
        super("student name is required");
    }
}
