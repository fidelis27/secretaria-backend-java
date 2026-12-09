package com.fidelis.secretaria.institution.domain;

public class InstitutionNameRequiredException extends RuntimeException {
    public InstitutionNameRequiredException() {
        super("institution name is required");
    }
}
