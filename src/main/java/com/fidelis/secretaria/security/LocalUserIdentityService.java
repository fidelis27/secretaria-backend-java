package com.fidelis.secretaria.security;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class LocalUserIdentityService {
    private static final String USER_COLUMNS = "id, name, email, auth_sub, status, super_admin";

    private final JdbcTemplate jdbcTemplate;

    public LocalUserIdentityService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<LocalUserPrincipal> findByAuthSub(String authSub) {
        return queryOne("SELECT " + USER_COLUMNS + " FROM users WHERE auth_sub = ?", authSub);
    }

    public Optional<LocalUserPrincipal> findByEmail(String email) {
        return queryOne("SELECT " + USER_COLUMNS + " FROM users WHERE email = ?", email);
    }

    public boolean linkAuthSub(String userId, String authSub) {
        return jdbcTemplate.update(
                "UPDATE users SET auth_sub = ? WHERE id = ? AND (auth_sub IS NULL OR auth_sub = '')",
                authSub,
                userId) == 1;
    }

    public LocalUserPrincipal findLinkedUser(String subject, String email) {
        Optional<LocalUserPrincipal> bySubject = findByAuthSub(subject);
        if (bySubject.isPresent()) {
            return bySubject.get();
        }

        Optional<LocalUserPrincipal> byEmail = findByEmail(email);
        if (byEmail.isEmpty()) {
            throw new IdentityForbiddenException("forbidden");
        }

        LocalUserPrincipal user = byEmail.get();
        if (user.authSub() != null && !user.authSub().isBlank() && !user.authSub().equals(subject)) {
            throw new IdentityForbiddenException("forbidden");
        }
        if (user.authSub() == null || user.authSub().isBlank()) {
            if (!linkAuthSub(user.id(), subject)) {
                throw new IdentityForbiddenException("forbidden");
            }
            return findByAuthSub(subject)
                    .orElseThrow(() -> new IdentityForbiddenException("forbidden"));
        }
        return user;
    }

    private Optional<LocalUserPrincipal> queryOne(String sql, String value) {
        List<LocalUserPrincipal> users = jdbcTemplate.query(sql, (resultSet, rowNumber) ->
                new LocalUserPrincipal(
                        resultSet.getString("id"),
                        resultSet.getString("name"),
                        resultSet.getString("email"),
                        resultSet.getString("auth_sub"),
                        resultSet.getString("status"),
                        resultSet.getBoolean("super_admin")),
                value);
        return users.stream().findFirst();
    }

    public static boolean hasSuperAdminRole(Map<String, Object> claims) {
        if (hasRole(claims.get("roles"))) {
            return true;
        }
        Object appMetadata = claims.get("app_metadata");
        if (appMetadata instanceof Map<?, ?> metadata) {
            return hasRole(metadata.get("roles"));
        }
        return false;
    }

    private static boolean hasRole(Object roles) {
        return roles instanceof List<?> values && values.contains("super_admin");
    }
}
