package com.fidelis.secretaria.institution.application;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import com.fidelis.secretaria.security.LocalUserPrincipal;

class InstitutionAccessServiceTest {
    private final JdbcTemplate jdbcTemplate =
            org.mockito.Mockito.mock(JdbcTemplate.class);
    private final InstitutionAccessService service =
            new InstitutionAccessService(jdbcTemplate);

    @Test
    void superAdminCanEditEveryInstitutionWithoutMembershipLookup() {
        LocalUserPrincipal user = user(true);

        assertTrue(service.canEdit(user, "institution-1"));
        assertTrue(service.visibleInstitutionIds(user).isEmpty());
    }

    @Test
    void nonSuperAdminNeedsAdminRoleToEdit() {
        LocalUserPrincipal user = user(false);
        when(jdbcTemplate.queryForObject(
                org.mockito.ArgumentMatchers.contains("mg.role = 'admin'"),
                eq(Integer.class),
                eq("user-1"),
                eq("institution-1")))
                .thenReturn(1);

        assertTrue(service.canEdit(user, "institution-1"));
    }

    @Test
    void nonAdminCannotEditInstitution() {
        LocalUserPrincipal user = user(false);
        when(jdbcTemplate.queryForObject(
                org.mockito.ArgumentMatchers.contains("mg.role = 'admin'"),
                eq(Integer.class),
                eq("user-1"),
                eq("institution-1")))
                .thenReturn(0);

        assertFalse(service.canEdit(user, "institution-1"));
    }

    @Test
    void visibleInstitutionsComeFromDistinctGroupMemberships() {
        LocalUserPrincipal user = user(false);
        when(jdbcTemplate.queryForList(
                org.mockito.ArgumentMatchers.contains("SELECT DISTINCT g.institution_id"),
                eq(String.class),
                eq("user-1")))
                .thenReturn(List.of("institution-1", "institution-2"));

        assertEquals(List.of("institution-1", "institution-2"),
                service.visibleInstitutionIds(user));
    }

    private static LocalUserPrincipal user(boolean superAdmin) {
        return new LocalUserPrincipal(
                "user-1", "User", "user@example.com", "subject-1", "active", superAdmin);
    }
}
