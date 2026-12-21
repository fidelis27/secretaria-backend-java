package com.fidelis.secretaria.user.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.fidelis.secretaria.user.domain.UserExceptions.*;

class UserTest {
    @Test
    void createsActiveNormalizedUser() {
        User user = User.create("  Ana Maria  ", " ANA@Example.COM ", false);

        assertEquals("Ana Maria", user.name());
        assertEquals("ana@example.com", user.email());
        assertEquals("active", user.status());
        assertEquals(false, user.superAdmin());
        assertEquals(32, user.id().length());
    }

    @Test
    void rejectsBlankName() {
        assertThrows(UserNameRequiredException.class,
                () -> User.create(" ", "ana@example.com", false));
    }

    @Test
    void rejectsMissingOrInvalidEmail() {
        assertThrows(UserEmailRequiredException.class,
                () -> User.create("Ana", " ", false));
        assertThrows(UserEmailInvalidException.class,
                () -> User.create("Ana", "not-an-email", false));
    }

    @Test
    void normalizesNameAndStatus() {
        User user = User.create("Ana", "ana@example.com", false)
                .withName("  Ana Costa  ")
                .withStatus("inactive");

        assertEquals("Ana Costa", user.name());
        assertEquals("inactive", user.status());
        assertThrows(UserStatusInvalidException.class,
                () -> user.withStatus("unknown"));
    }
}
