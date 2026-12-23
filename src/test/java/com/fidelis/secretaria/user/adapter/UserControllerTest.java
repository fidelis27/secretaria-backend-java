package com.fidelis.secretaria.user.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;

import com.fidelis.secretaria.security.LocalUserPrincipal;
import com.fidelis.secretaria.user.application.UserService;
import com.fidelis.secretaria.user.domain.User;
import com.fidelis.secretaria.user.domain.UserExceptions.*;
import com.fidelis.secretaria.event.application.EventService;

class UserControllerTest {
    private final UserService service =
            org.mockito.Mockito.mock(UserService.class);
    private final EventService eventService =
            org.mockito.Mockito.mock(EventService.class);
    private final UserController controller = new UserController(service, eventService);

    @Test
    void onlySuperAdminCanListUsers() {
        when(service.listAll()).thenReturn(List.of(user("user-1", false)));

        assertThrows(AccessDeniedException.class,
                () -> controller.list(principal("actor", false)));
        assertEquals(List.of(user("user-1", false)),
                controller.list(principal("actor", true)));
    }

    @Test
    void onlySuperAdminCanCreateUsers() {
        assertThrows(AccessDeniedException.class,
                () -> controller.create(
                        principal("actor", false),
                        new UserController.CreateUserRequest("Ana", "ana@example.com", false)));
    }

    @Test
    void superAdminCanCreateUser() {
        User created = user("user-1", false);
        when(service.create("Ana", "ana@example.com", false)).thenReturn(created);

        var response = controller.create(
                principal("actor", true),
                new UserController.CreateUserRequest("Ana", "ana@example.com", false));

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(created, response.getBody());
        verify(eventService).publishBestEffort(
                eq("USER_CREATED"),
                eq("backend.user"),
                isNull(),
                isNull(),
                any());
    }

    @Test
    void cannotDeactivateSelf() {
        LocalUserPrincipal actor = principal("user-1", true);
        when(service.findById("user-1")).thenReturn(user("user-1", false));

        assertThrows(CannotDeactivateSelfException.class,
                () -> controller.update(
                        actor,
                        "user-1",
                        new UserController.UpdateUserRequest(null, "inactive")));
    }

    @Test
    void cannotDeactivateLastActiveSuperAdmin() {
        LocalUserPrincipal actor = principal("actor", true);
        when(service.findById("user-1")).thenReturn(user("user-1", true));
        when(service.countActiveSuperAdmins()).thenReturn(1);

        assertThrows(NoActiveSuperAdminException.class,
                () -> controller.update(
                        actor,
                        "user-1",
                        new UserController.UpdateUserRequest(null, "inactive")));
    }

    @Test
    void canUpdateNameOrStatus() {
        LocalUserPrincipal actor = principal("actor", true);
        when(service.findById("user-1")).thenReturn(user("user-1", false));
        User updated = user("user-1", false).withName("Ana Costa");
        when(service.update("user-1", "Ana Costa", null)).thenReturn(updated);

        assertEquals(updated, controller.update(
                actor,
                "user-1",
                new UserController.UpdateUserRequest("Ana Costa", null)));
        verify(service).update("user-1", "Ana Costa", null);
    }

    private static LocalUserPrincipal principal(String id, boolean superAdmin) {
        return new LocalUserPrincipal(
                id, "Actor", "actor@example.com", "subject-" + id, "active", superAdmin);
    }

    private static User user(String id, boolean superAdmin) {
        return new User(id, "Ana", "ana@example.com", null, "active", superAdmin);
    }
}
