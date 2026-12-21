package com.fidelis.secretaria.group.application;

import java.util.List;

import org.springframework.stereotype.Service;

import com.fidelis.secretaria.group.domain.Candidate;
import com.fidelis.secretaria.group.domain.Group;
import com.fidelis.secretaria.group.domain.GroupExceptions.*;
import com.fidelis.secretaria.group.domain.GroupRepository;
import com.fidelis.secretaria.group.domain.Membership;

@Service
public class GroupService {
    private final GroupRepository repository;

    public GroupService(GroupRepository repository) {
        this.repository = repository;
    }

    public Group create(String institutionId, String name) {
        return repository.create(Group.create(institutionId, name));
    }

    public List<Group> listAll() {
        return repository.findAll();
    }

    public List<Group> listVisible(List<String> institutionIds) {
        return repository.findVisibleToInstitutions(institutionIds);
    }

    public Group findById(String id) {
        return repository.findById(id).orElseThrow(GroupNotFoundException::new);
    }

    public Membership addMembership(String userId, String groupId, String institutionId, String role) {
        return repository.addMembership(Membership.create(userId, groupId, institutionId, role));
    }

    public List<Membership> memberships(String groupId) {
        return repository.findMemberships(groupId);
    }

    public Membership updateMembershipRole(String groupId, String userId, String role) {
        if (userId == null || userId.trim().isEmpty()) {
            throw new UserIdRequiredException();
        }
        if (!"admin".equals(role) && !"member".equals(role)) {
            throw new InvalidRoleException();
        }
        return repository.updateMembershipRole(groupId, userId.trim(), role);
    }

    public void removeMembership(String groupId, String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            throw new UserIdRequiredException();
        }
        repository.removeMembership(groupId, userId.trim());
    }

    public List<Candidate> candidates(String groupId) {
        return repository.findCandidates(groupId);
    }
}
