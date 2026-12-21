package com.fidelis.secretaria.group.domain;

public final class GroupExceptions {
    private GroupExceptions() {
    }

    public static class GroupInstitutionRequiredException extends RuntimeException {
        public GroupInstitutionRequiredException() {
            super("group institution id is required");
        }
    }

    public static class GroupNameRequiredException extends RuntimeException {
        public GroupNameRequiredException() {
            super("group name is required");
        }
    }

    public static class GroupNotFoundException extends RuntimeException {
        public GroupNotFoundException() {
            super("group not found");
        }
    }

    public static class InvalidRoleException extends RuntimeException {
        public InvalidRoleException() {
            super("membership role is invalid");
        }
    }

    public static class UserIdRequiredException extends RuntimeException {
        public UserIdRequiredException() {
            super("membership user id is required");
        }
    }

    public static class MembershipNotFoundException extends RuntimeException {
        public MembershipNotFoundException() {
            super("membership not found");
        }
    }

    public static class LastAdminRequiredException extends RuntimeException {
        public LastAdminRequiredException() {
            super("o grupo deve manter ao menos um administrador");
        }
    }

    public static class DuplicateMembershipException extends RuntimeException {
        public DuplicateMembershipException() {
            super("usuario ja pertence ao grupo");
        }
    }
}
