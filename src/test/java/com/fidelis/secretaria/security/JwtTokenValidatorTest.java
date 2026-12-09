package com.fidelis.secretaria.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class JwtTokenValidatorTest {
    private static final String ISSUER = "https://project.example/auth/v1";
    private static final String AUDIENCE = "authenticated";

    @Test
    void acceptsTokenWithExpectedIssuerAudienceAndTimes() {
        var result = SecurityConfiguration.tokenValidator(ISSUER, AUDIENCE)
                .validate(token(ISSUER, List.of(AUDIENCE), Instant.now()));

        assertFalse(result.hasErrors());
    }

    @Test
    void rejectsTokenFromAnotherIssuer() {
        var result = SecurityConfiguration.tokenValidator(ISSUER, AUDIENCE)
                .validate(token("https://attacker.example", List.of(AUDIENCE), Instant.now()));

        assertTrue(result.hasErrors());
    }

    @Test
    void rejectsTokenWithWrongAudience() {
        var result = SecurityConfiguration.tokenValidator(ISSUER, AUDIENCE)
                .validate(token(ISSUER, List.of("other"), Instant.now()));

        assertTrue(result.hasErrors());
    }

    @Test
    void rejectsTokenIssuedTooFarInTheFuture() {
        var result = SecurityConfiguration.tokenValidator(ISSUER, AUDIENCE)
                .validate(token(ISSUER, List.of(AUDIENCE), Instant.now().plusSeconds(31)));

        assertTrue(result.hasErrors());
    }

    private static Jwt token(String issuer, List<String> audience, Instant issuedAt) {
        return Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .issuer(issuer)
                .audience(audience)
                .issuedAt(issuedAt)
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
    }
}
