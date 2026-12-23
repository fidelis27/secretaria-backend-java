package com.fidelis.secretaria.group.adapter;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.fidelis.secretaria.group.application.GroupService;
import com.fidelis.secretaria.group.domain.Candidate;
import com.fidelis.secretaria.group.domain.Group;
import com.fidelis.secretaria.group.domain.GroupExceptions.*;
import com.fidelis.secretaria.group.domain.Membership;
import com.fidelis.secretaria.institution.application.InstitutionAccessService;
import com.fidelis.secretaria.security.LocalUserPrincipal;
import com.fidelis.secretaria.event.application.EventService;

@RestController
public class GroupController {
    private final GroupService groupService;
    private final InstitutionAccessService institutionAccessService;
    private final EventService eventService;

    public GroupController(
            GroupService groupService,
            InstitutionAccessService institutionAccessService) {
        this(groupService, institutionAccessService, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public GroupController(
            GroupService groupService,
            InstitutionAccessService institutionAccessService,
            EventService eventService) {
        this.groupService = groupService;
        this.institutionAccessService = institutionAccessService;
        this.eventService = eventService;
    }

    @GetMapping("/groups")
    public List<Group> list(@AuthenticationPrincipal LocalUserPrincipal user) {
        if (user.superAdmin()) {
            return groupService.listAll();
        }
        return groupService.listVisible(institutionAccessService.visibleInstitutionIds(user));
    }

    @PostMapping("/groups")
    public ResponseEntity<Group> create(
            @AuthenticationPrincipal LocalUserPrincipal user,
            @RequestBody CreateGroupRequest request) {
        if (!user.superAdmin()) {
            throw new com.fidelis.secretaria.institution.adapter.InstitutionForbiddenException();
        }
        Group created = groupService.create(request.institutionId(), request.name());
        if (eventService != null) {
            eventService.publishBestEffort(
                    "GROUP_CREATED",
                    "backend.group",
                    null,
                    List.of(created.institutionId()),
                    created);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/groups/{groupId}/members")
    public List<Membership> listMemberships(
            @AuthenticationPrincipal LocalUserPrincipal user,
            @PathVariable String groupId) {
        requireGroupExistsAndManaged(user, groupId);
        return groupService.memberships(groupId);
    }

    @PostMapping("/groups/{groupId}/members")
    public ResponseEntity<Membership> addMembership(
            @AuthenticationPrincipal LocalUserPrincipal user,
            @PathVariable String groupId,
            @RequestBody AddMembershipRequest request) {
        Group group = requireGroupExistsAndManaged(user, groupId);
        Membership membership = groupService.addMembership(
                request.userId(), groupId, group.institutionId(), request.role());
        if (eventService != null) {
            eventService.publishBestEffort(
                    "GROUP_MEMBERSHIP_CREATED",
                    "backend.group",
                    null,
                    List.of(group.institutionId()),
                    java.util.Map.of(
                            "actorId", user.id(),
                            "targetId", request.userId(),
                            "before", java.util.Map.of(),
                            "after", java.util.Map.of("role", membership.role())));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(membership);
    }

    @PatchMapping("/groups/{groupId}/members/{userId}")
    public Membership updateMembership(
            @AuthenticationPrincipal LocalUserPrincipal user,
            @PathVariable String groupId,
            @PathVariable String userId,
            @RequestBody UpdateMembershipRequest request) {
        requireGroupExistsAndManaged(user, groupId);
        Membership updated = groupService.updateMembershipRole(
                groupId, userId, request.role());
        publishMembershipEvent("GROUP_MEMBERSHIP_UPDATED", user, groupId, userId,
                java.util.Map.of("role", updated.role()));
        return updated;
    }

    @DeleteMapping("/groups/{groupId}/members/{userId}")
    public ResponseEntity<Void> removeMembership(
            @AuthenticationPrincipal LocalUserPrincipal user,
            @PathVariable String groupId,
            @PathVariable String userId) {
        requireGroupExistsAndManaged(user, groupId);
        groupService.removeMembership(groupId, userId);
        publishMembershipEvent("GROUP_MEMBERSHIP_REMOVED", user, groupId, userId, null);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/groups/{groupId}/candidates")
    public List<Candidate> candidates(
            @AuthenticationPrincipal LocalUserPrincipal user,
            @PathVariable String groupId) {
        requireGroupExistsAndManaged(user, groupId);
        return groupService.candidates(groupId);
    }

    private Group requireGroupExistsAndManaged(LocalUserPrincipal user, String groupId) {
        Group group = groupService.findById(groupId);
        if (!institutionAccessService.canManageGroup(user, groupId)) {
            throw new com.fidelis.secretaria.institution.adapter.InstitutionForbiddenException();
        }
        return group;
    }

    public record CreateGroupRequest(String institutionId, String name) {
    }

    public record AddMembershipRequest(String userId, String role) {
    }

    public record UpdateMembershipRequest(String role) {
    }

    private void publishMembershipEvent(
            String type,
            LocalUserPrincipal actor,
            String groupId,
            String targetId,
            Object after) {
        if (eventService == null) {
            return;
        }
        Group group = groupService.findById(groupId);
        eventService.publishBestEffort(
                type,
                "backend.group",
                null,
                List.of(group.institutionId()),
                java.util.Map.of(
                        "actorId", actor.id(),
                        "targetId", targetId,
                        "before", java.util.Map.of(),
                        "after", after == null ? java.util.Map.of() : after));
    }
}
