package com.fidelis.secretaria.user.domain;

public final class UserExceptions {
    private UserExceptions() {
    }

    public static class UserNameRequiredException extends RuntimeException {
        public UserNameRequiredException() {
            super("user name is required");
        }
    }

    public static class UserEmailRequiredException extends RuntimeException {
        public UserEmailRequiredException() {
            super("user email is required");
        }
    }

    public static class UserEmailInvalidException extends RuntimeException {
        public UserEmailInvalidException() {
            super("user email is invalid");
        }
    }

    public static class UserStatusInvalidException extends RuntimeException {
        public UserStatusInvalidException() {
            super("user status is invalid");
        }
    }

    public static class UserNotFoundException extends RuntimeException {
        public UserNotFoundException() {
            super("user not found");
        }
    }

    public static class CannotDeactivateSelfException extends RuntimeException {
        public CannotDeactivateSelfException() {
            super("voce nao pode desativar o proprio usuario");
        }
    }

    public static class NoActiveSuperAdminException extends RuntimeException {
        public NoActiveSuperAdminException() {
            super("deve permanecer ao menos um superadmin ativo");
        }
    }
}
