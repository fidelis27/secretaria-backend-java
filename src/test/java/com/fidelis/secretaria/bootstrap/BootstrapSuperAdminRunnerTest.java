package com.fidelis.secretaria.bootstrap;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.jdbc.core.JdbcTemplate;

class BootstrapSuperAdminRunnerTest {
    private final JdbcTemplate jdbcTemplate =
            org.mockito.Mockito.mock(JdbcTemplate.class);

    @Test
    void doesNothingWhenNoEmailIsConfigured() {
        BootstrapSuperAdminRunner runner =
                new BootstrapSuperAdminRunner(jdbcTemplate, " ");

        runner.run(new DefaultApplicationArguments(new String[0]));

        verify(jdbcTemplate, never()).queryForObject(
                org.mockito.ArgumentMatchers.contains("SELECT COUNT(*)"),
                eq(Integer.class));
    }

    @Test
    void doesNothingWhenSuperAdminAlreadyExists() {
        when(jdbcTemplate.queryForObject(
                org.mockito.ArgumentMatchers.contains("SELECT COUNT(*)"),
                eq(Integer.class)))
                .thenReturn(1);
        BootstrapSuperAdminRunner runner =
                new BootstrapSuperAdminRunner(jdbcTemplate, "admin@example.com");

        runner.run(new DefaultApplicationArguments(new String[0]));

        verify(jdbcTemplate, never()).queryForList(
                org.mockito.ArgumentMatchers.contains("SELECT id"),
                eq(String.class),
                eq("admin@example.com"));
    }

    @Test
    void promotesExistingPreProvisionedUser() {
        when(jdbcTemplate.queryForObject(
                org.mockito.ArgumentMatchers.contains("SELECT COUNT(*)"),
                eq(Integer.class)))
                .thenReturn(0);
        when(jdbcTemplate.queryForList(
                org.mockito.ArgumentMatchers.contains("SELECT id"),
                eq(String.class),
                eq("admin@example.com")))
                .thenReturn(List.of("user-1"));
        BootstrapSuperAdminRunner runner =
                new BootstrapSuperAdminRunner(jdbcTemplate, "admin@example.com");

        runner.run(new DefaultApplicationArguments(new String[0]));

        verify(jdbcTemplate).update(
                org.mockito.ArgumentMatchers.contains("UPDATE users SET super_admin"),
                eq("admin@example.com"));
    }

    @Test
    void createsBootstrapSuperAdminWhenUserDoesNotExist() {
        when(jdbcTemplate.queryForObject(
                org.mockito.ArgumentMatchers.contains("SELECT COUNT(*)"),
                eq(Integer.class)))
                .thenReturn(0);
        when(jdbcTemplate.queryForList(
                org.mockito.ArgumentMatchers.contains("SELECT id"),
                eq(String.class),
                eq("admin@example.com")))
                .thenReturn(List.of());
        BootstrapSuperAdminRunner runner =
                new BootstrapSuperAdminRunner(jdbcTemplate, "admin@example.com");

        runner.run(new DefaultApplicationArguments(new String[0]));

        verify(jdbcTemplate).update(
                org.mockito.ArgumentMatchers.contains("INSERT INTO users"),
                org.mockito.ArgumentMatchers.anyString(),
                eq("admin@example.com"));
    }
}
