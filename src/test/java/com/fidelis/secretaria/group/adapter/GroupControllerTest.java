package com.fidelis.secretaria.group.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.fidelis.secretaria.group.application.GroupService;
import com.fidelis.secretaria.group.domain.Group;
import com.fidelis.secretaria.group.domain.Membership;
import com.fidelis.secretaria.institution.application.InstitutionAccessService;
import com.fidelis.secretaria.institution.adapter.InstitutionForbiddenException;
import com.fidelis.secretaria.security.LocalUserPrincipal;

class GroupControllerTest {
    private final GroupService groupService =
            org.mockito.Mockito.mock(GroupService.class);
    private final InstitutionAccessService access =
            org.mockito.Mockito.mock(InstitutionAccessService.class);
    private final GroupController controller =
            new GroupController(groupService, access);

    @Test
    void superAdminListsAllGroups() {
        LocalUserPrincipal user = principal(true);
        List<Group> groups = List.of(
                new Group("group-1", "institution-1", "Secretaria", "Fatec"));
        when(groupService.listAll()).thenReturn(groups);

        assertEquals(groups, controller.list(user));
    }

    @Test
    void onlySuperAdminCreatesGroups() {
        assertThrows(InstitutionForbiddenException.class,
                () -> controller.create(
                        principal(false),
                        new GroupController.CreateGroupRequest("institution-1", "Secretaria")));
    }

    @Test
    void superAdminCreatesGroup() {
        LocalUserPrincipal user = principal(true);
        Group group = new Group(
                "group-1", "institution-1", "Secretaria", "Fatec");
        when(groupService.create("institution-1", "Secretaria")).thenReturn(group);

        var response = controller.create(
                user,
                new GroupController.CreateGroupRequest("institution-1", "Secretaria"));

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(group, response.getBody());
    }

    @Test
    void groupMemberCannotManageMemberships() {
        LocalUserPrincipal user = principal(false);
        Group group = new Group(
                "group-1", "institution-1", "Secretaria", "Fatec");
        when(groupService.findById("group-1")).thenReturn(group);
        when(access.canManageGroup(user, "group-1")).thenReturn(false);

        assertThrows(InstitutionForbiddenException.class,
                () -> controller.listMemberships(user, "group-1"));
    }

    @Test
    void groupAdminCanUpdateMembership() {
        LocalUserPrincipal user = principal(false);
        Group group = new Group(
                "group-1", "institution-1", "Secretaria", "Fatec");
        Membership updated = new Membership(
                "user-1", "group-1", "institution-1", "member", "Ana", "ana@example.com");
        when(groupService.findById("group-1")).thenReturn(group);
        when(access.canManageGroup(user, "group-1")).thenReturn(true);
        when(groupService.updateMembershipRole("group-1", "user-1", "member"))
                .thenReturn(updated);

        assertEquals(updated, controller.updateMembership(
                user,
                "group-1",
                "user-1",
                new GroupController.UpdateMembershipRequest("member")));
    }

    private static LocalUserPrincipal principal(boolean superAdmin) {
        return new LocalUserPrincipal(
                "user-1", "Admin", "admin@example.com", "subject-1", "active", superAdmin);
    }
}
