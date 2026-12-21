package com.fidelis.secretaria.group.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.fidelis.secretaria.group.domain.GroupExceptions.*;

class GroupTest {
    @Test
    void createsNormalizedGroup() {
        Group group = Group.create(" institution-1 ", "  Secretaria  ");

        assertEquals("institution-1", group.institutionId());
        assertEquals("Secretaria", group.name());
        assertEquals(32, group.id().length());
    }

    @Test
    void rejectsMissingInstitutionOrName() {
        assertThrows(GroupInstitutionRequiredException.class,
                () -> Group.create(" ", "Secretaria"));
        assertThrows(GroupNameRequiredException.class,
                () -> Group.create("institution-1", " "));
    }

    @Test
    void validatesMembershipRole() {
        Membership membership = Membership.create(
                "user-1", "group-1", "institution-1", "admin");
        assertEquals("admin", membership.role());
        assertThrows(InvalidRoleException.class,
                () -> Membership.create("user-1", "group-1", "institution-1", "owner"));
    }
}
