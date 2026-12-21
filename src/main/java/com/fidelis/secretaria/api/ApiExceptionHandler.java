package com.fidelis.secretaria.api;

import java.sql.SQLException;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.fidelis.secretaria.institution.adapter.InstitutionForbiddenException;
import com.fidelis.secretaria.institution.domain.InstitutionNameRequiredException;
import com.fidelis.secretaria.student.domain.StudentNameRequiredException;
import com.fidelis.secretaria.student.domain.StudentInstitutionRequiredException;
import com.fidelis.secretaria.enrollment.domain.EnrollmentExceptions.*;
import com.fidelis.secretaria.enrollment.adapter.EnrollmentController.InvalidSuspensionDateException;
import com.fidelis.secretaria.user.domain.UserExceptions.*;
import com.fidelis.secretaria.group.domain.GroupExceptions.*;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler({
            GroupInstitutionRequiredException.class,
            GroupNameRequiredException.class,
            InvalidRoleException.class,
            UserIdRequiredException.class
    })
    ResponseEntity<Map<String, String>> handleGroupBadRequest(RuntimeException exception) {
        return error(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler({
            GroupNotFoundException.class,
            MembershipNotFoundException.class
    })
    ResponseEntity<Map<String, String>> handleGroupNotFound(RuntimeException exception) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler({
            LastAdminRequiredException.class,
            DuplicateMembershipException.class
    })
    ResponseEntity<Map<String, String>> handleGroupConflict(RuntimeException exception) {
        return error(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<Map<String, String>> handleAccessDenied(AccessDeniedException exception) {
        return error(HttpStatus.FORBIDDEN, "forbidden");
    }

    @ExceptionHandler({
            UserNameRequiredException.class,
            UserEmailRequiredException.class,
            UserEmailInvalidException.class,
            UserStatusInvalidException.class
    })
    ResponseEntity<Map<String, String>> handleUserBadRequest(RuntimeException exception) {
        return error(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(UserNotFoundException.class)
    ResponseEntity<Map<String, String>> handleUserNotFound(UserNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(CannotDeactivateSelfException.class)
    ResponseEntity<Map<String, String>> handleCannotDeactivateSelf(CannotDeactivateSelfException exception) {
        return error(HttpStatus.FORBIDDEN, exception.getMessage());
    }

    @ExceptionHandler(NoActiveSuperAdminException.class)
    ResponseEntity<Map<String, String>> handleNoActiveSuperAdmin(NoActiveSuperAdminException exception) {
        return error(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(InstitutionNameRequiredException.class)
    ResponseEntity<Map<String, String>> handleMissingInstitutionName(InstitutionNameRequiredException exception) {
        return error(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(InstitutionForbiddenException.class)
    ResponseEntity<Map<String, String>> handleForbidden(InstitutionForbiddenException exception) {
        return error(HttpStatus.FORBIDDEN, exception.getMessage());
    }

    @ExceptionHandler({
            StudentNameRequiredException.class,
            StudentInstitutionRequiredException.class,
            StudentIdRequiredException.class,
            InstitutionIdRequiredException.class,
            EnrollmentIdRequiredException.class,
            SuspensionReasonRequiredException.class,
            SuspensionDateRequiredException.class,
            InvalidSuspensionDateException.class
    })
    ResponseEntity<Map<String, String>> handleBadRequest(RuntimeException exception) {
        return error(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(EnrollmentNotFoundException.class)
    ResponseEntity<Map<String, String>> handleEnrollmentNotFound(EnrollmentNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler({
            SourceEnrollmentNotActiveException.class,
            EnrollmentNotActiveException.class,
            EnrollmentNotSuspendedException.class
    })
    ResponseEntity<Map<String, String>> handleEnrollmentConflict(RuntimeException exception) {
        return error(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, String>> handleInvalidBody(HttpMessageNotReadableException exception) {
        return error(HttpStatus.BAD_REQUEST, "invalid JSON body");
    }

    @ExceptionHandler(DatabaseOperationException.class)
    ResponseEntity<Map<String, String>> handleDatabaseOperation(DatabaseOperationException exception) {
        SQLException sqlException = findSqlException(exception);
        if (sqlException != null) {
            int errorCode = sqlException.getErrorCode();
            if (errorCode == 1062) {
                return error(HttpStatus.CONFLICT, "registro duplicado");
            }
            if (errorCode == 1451 || errorCode == 1452) {
                return error(HttpStatus.UNPROCESSABLE_ENTITY, "referencia informada nao existe");
            }
            if (List.of(1040, 1045, 2002, 2003, 2005, 2013).contains(errorCode)) {
                return error(HttpStatus.FAILED_DEPENDENCY, "database unavailable");
            }
            String sqlState = sqlException.getSQLState();
            if (sqlState != null
                    && (sqlState.startsWith("08") || sqlState.startsWith("28")
                            || sqlState.equals("HYT00") || sqlState.equals("HYT01"))) {
                return error(HttpStatus.FAILED_DEPENDENCY, "database unavailable");
            }
        }
        if (hasDatabaseUnavailableCause(exception)) {
            return error(HttpStatus.FAILED_DEPENDENCY, "database unavailable");
        }
        return error(HttpStatus.INTERNAL_SERVER_ERROR, exception.fallbackMessage());
    }

    private static SQLException findSqlException(Throwable throwable) {
        Set<Throwable> visited = new HashSet<>();
        Throwable current = throwable;
        while (current != null && visited.add(current)) {
            if (current instanceof SQLException sqlException) {
                return sqlException;
            }
            current = current.getCause();
        }
        return null;
    }

    private static boolean hasDatabaseUnavailableCause(Throwable throwable) {
        Set<Throwable> visited = new HashSet<>();
        Throwable current = throwable;
        while (current != null && visited.add(current)) {
            if (current instanceof DataAccessResourceFailureException
                    || current instanceof CannotGetJdbcConnectionException
                    || current instanceof QueryTimeoutException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("error", message));
    }
}
