package com.fidelis.secretaria.group.domain;

public record Membership(
        String userId,
        String groupId,
        String institutionId,
        String role,
        String userName,
        String userEmail) {
    public static Membership create(String userId, String groupId, String institutionId, String role) {
        if (userId == null || userId.trim().isEmpty()) {
            throw new GroupExceptions.UserIdRequiredException();
        }
        if (groupId == null || groupId.trim().isEmpty()) {
            throw new GroupExceptions.MembershipNotFoundException();
        }
        if (!"admin".equals(role) && !"member".equals(role)) {
            throw new GroupExceptions.InvalidRoleException();
        }
        return new Membership(userId.trim(), groupId.trim(), institutionId, role, null, null);
    }
}
