package com.fidelis.secretaria.institution.adapter;

public class InstitutionForbiddenException extends RuntimeException {
    public InstitutionForbiddenException() {
        super("forbidden");
    }
}
