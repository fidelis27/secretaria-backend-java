package com.fidelis.secretaria.security;

public class IdentityForbiddenException extends RuntimeException {
    public IdentityForbiddenException(String message) {
        super(message);
    }
}
