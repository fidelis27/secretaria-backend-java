package com.fidelis.secretaria.user.adapter;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fidelis.secretaria.security.LocalUserPrincipal;
import com.fidelis.secretaria.user.application.UserService;
import com.fidelis.secretaria.user.domain.User;
import com.fidelis.secretaria.user.domain.UserExceptions.*;
import com.fidelis.secretaria.event.application.EventService;

@RestController
@RequestMapping("/users")
public class UserController {
    private final UserService userService;
    private final EventService eventService;

    public UserController(UserService userService) {
        this(userService, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public UserController(UserService userService, EventService eventService) {
        this.userService = userService;
        this.eventService = eventService;
    }

    @GetMapping
    public List<User> list(@AuthenticationPrincipal LocalUserPrincipal actor) {
        requireSuperAdmin(actor);
        return userService.listAll();
    }

    @PostMapping
    public ResponseEntity<User> create(
            @AuthenticationPrincipal LocalUserPrincipal actor,
            @RequestBody CreateUserRequest request) {
        requireSuperAdmin(actor);
        User created = userService.create(
                request.name(),
                request.email(),
                request.superAdmin() != null && request.superAdmin());
        if (eventService != null) {
            eventService.publishBestEffort(
                    "USER_CREATED",
                    "backend.user",
                    null,
                    null,
                    java.util.Map.of(
                            "actorId", actor.id(),
                            "targetId", created.id(),
                            "before", java.util.Map.of(),
                            "after", java.util.Map.of(
                                    "name", created.name(),
                                    "email", created.email(),
                                    "status", created.status(),
                                    "superAdmin", created.superAdmin())));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/{userId}")
    public User update(
            @AuthenticationPrincipal LocalUserPrincipal actor,
            @PathVariable String userId,
            @RequestBody UpdateUserRequest request) {
        requireSuperAdmin(actor);

        User target = userService.findById(userId);
        if ("inactive".equals(request.status()) && target.id().equals(actor.id())) {
            throw new CannotDeactivateSelfException();
        }
        if ("inactive".equals(request.status())
                && target.superAdmin()
                && "active".equals(target.status())
                && userService.countActiveSuperAdmins() <= 1) {
            throw new NoActiveSuperAdminException();
        }
        User updated = userService.update(userId, request.name(), request.status());
        if (eventService != null) {
            eventService.publishBestEffort(
                    "USER_UPDATED",
                    "backend.user",
                    null,
                    null,
                    java.util.Map.of(
                            "actorId", actor.id(),
                            "targetId", target.id(),
                            "before", java.util.Map.of(
                                    "name", target.name(),
                                    "status", target.status(),
                                    "superAdmin", target.superAdmin()),
                            "after", java.util.Map.of(
                                    "name", updated.name(),
                                    "status", updated.status(),
                                    "superAdmin", updated.superAdmin())));
        }
        return updated;
    }

    private static void requireSuperAdmin(LocalUserPrincipal actor) {
        if (!actor.superAdmin()) {
            throw new AccessDeniedException("forbidden");
        }
    }

    public record CreateUserRequest(String name, String email, Boolean superAdmin) {
    }

    public record UpdateUserRequest(String name, String status) {
    }
}
