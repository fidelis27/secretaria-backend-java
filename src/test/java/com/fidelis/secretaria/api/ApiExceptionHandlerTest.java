package com.fidelis.secretaria.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.SQLException;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.UncategorizedSQLException;

class ApiExceptionHandlerTest {
    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void mapsDuplicateEntriesToConflict() {
        var exception = new DatabaseOperationException(
                "could not create institution",
                new UncategorizedSQLException("create institution", "INSERT", new SQLException("duplicate", "23000", 1062)));

        var response = handler.handleDatabaseOperation(exception);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("registro duplicado", response.getBody().get("error"));
    }

    @Test
    void mapsForeignKeyViolationsToUnprocessableEntity() {
        var exception = new DatabaseOperationException(
                "could not create institution",
                new UncategorizedSQLException("create institution", "INSERT", new SQLException("foreign key", "23000", 1452)));

        var response = handler.handleDatabaseOperation(exception);

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, response.getStatusCode());
        assertEquals("referencia informada nao existe", response.getBody().get("error"));
    }

    @Test
    void mapsUnavailableDatabaseToFailedDependency() {
        var exception = new DatabaseOperationException(
                "could not list institutions",
                new DataAccessResourceFailureException("connection failed"));

        var response = handler.handleDatabaseOperation(exception);

        assertEquals(HttpStatus.FAILED_DEPENDENCY, response.getStatusCode());
        assertEquals("database unavailable", response.getBody().get("error"));
    }

    @Test
    void doesNotHideUnexpectedDatabaseErrors() {
        var exception = new DatabaseOperationException(
                "could not list institutions",
                new BadSqlGrammarException("list institutions", "SELECT invalid", new SQLException("invalid column")));

        var response = handler.handleDatabaseOperation(exception);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("could not list institutions", response.getBody().get("error"));
    }
}
