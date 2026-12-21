package com.fidelis.secretaria.user.domain;

import java.util.UUID;
import java.util.Locale;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fidelis.secretaria.user.domain.UserExceptions.*;

public record User(
        String id,
        String name,
        String email,
        @JsonIgnore String authSub,
        String status,
        @JsonProperty("superAdmin") boolean superAdmin) {
    public static User create(String name, String email, boolean superAdmin) {
        String normalizedName = name == null ? "" : name.trim();
        if (normalizedName.isEmpty()) {
            throw new UserNameRequiredException();
        }
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (normalizedEmail.isEmpty()) {
            throw new UserEmailRequiredException();
        }
        if (!normalizedEmail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new UserEmailInvalidException();
        }
        return new User(
                UUID.randomUUID().toString().replace("-", ""),
                normalizedName,
                normalizedEmail,
                null,
                "active",
                superAdmin);
    }

    public User withName(String name) {
        String normalizedName = name == null ? "" : name.trim();
        if (normalizedName.isEmpty()) {
            throw new UserNameRequiredException();
        }
        return new User(id, normalizedName, email, authSub, status, superAdmin);
    }

    public User withStatus(String status) {
        if (!"active".equals(status) && !"inactive".equals(status)) {
            throw new UserStatusInvalidException();
        }
        return new User(id, name, email, authSub, status, superAdmin);
    }
}
