package com.fidelis.secretaria.api;

import org.springframework.dao.DataAccessException;

public class DatabaseOperationException extends RuntimeException {
    private final String fallbackMessage;

    public DatabaseOperationException(String fallbackMessage, DataAccessException cause) {
        super(fallbackMessage, cause);
        this.fallbackMessage = fallbackMessage;
    }

    public String fallbackMessage() {
        return fallbackMessage;
    }
}
