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

@RestController
public class GroupController {
    private final GroupService groupService;
    private final InstitutionAccessService institutionAccessService;

    public GroupController(
            GroupService groupService,
            InstitutionAccessService institutionAccessService) {
        this.groupService = groupService;
        this.institutionAccessService = institutionAccessService;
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
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(groupService.create(request.institutionId(), request.name()));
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
        return ResponseEntity.status(HttpStatus.CREATED).body(membership);
    }

    @PatchMapping("/groups/{groupId}/members/{userId}")
    public Membership updateMembership(
            @AuthenticationPrincipal LocalUserPrincipal user,
            @PathVariable String groupId,
            @PathVariable String userId,
            @RequestBody UpdateMembershipRequest request) {
        requireGroupExistsAndManaged(user, groupId);
        return groupService.updateMembershipRole(groupId, userId, request.role());
    }

    @DeleteMapping("/groups/{groupId}/members/{userId}")
    public ResponseEntity<Void> removeMembership(
            @AuthenticationPrincipal LocalUserPrincipal user,
            @PathVariable String groupId,
            @PathVariable String userId) {
        requireGroupExistsAndManaged(user, groupId);
        groupService.removeMembership(groupId, userId);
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
}
