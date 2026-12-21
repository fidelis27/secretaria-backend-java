package com.fidelis.secretaria.group.domain;

import java.util.List;
import java.util.Optional;

public interface GroupRepository {
    Group create(Group group);

    List<Group> findAll();

    List<Group> findVisibleToInstitutions(List<String> institutionIds);

    Optional<Group> findById(String id);

    Membership addMembership(Membership membership);

    List<Membership> findMemberships(String groupId);

    Membership updateMembershipRole(String groupId, String userId, String role);

    void removeMembership(String groupId, String userId);

    List<Candidate> findCandidates(String groupId);
}
