package com.fidelis.secretaria.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class LocalIdentityFilterTest {
    private final LocalUserIdentityService identityService =
            org.mockito.Mockito.mock(LocalUserIdentityService.class);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void grantsSuperAdminOnlyWhenLocalAndTokenRolesPermitIt() throws Exception {
        when(identityService.findLinkedUser("subject-1", "admin@example.com"))
                .thenReturn(new LocalUserPrincipal(
                        "user-1", "Admin", "admin@example.com", "subject-1", "active", true));
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(token(true, Map.of("app_metadata", Map.of(
                        "roles", List.of("super_admin"))))));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reachedHandler = new AtomicBoolean();

        filter(false).doFilter(
                request(),
                response,
                (request, servletResponse) -> reachedHandler.set(true));

        assertTrue(reachedHandler.get());
        assertEquals(200, response.getStatus());
        assertEquals("no-store", response.getHeader("Cache-Control"));
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        assertTrue(authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_SUPER_ADMIN")));
        assertEquals("user-1", ((LocalUserPrincipal) authentication.getPrincipal()).id());
    }

    @Test
    void doesNotGrantSuperAdminWhenTheLocalFlagIsFalse() throws Exception {
        when(identityService.findLinkedUser("subject-1", "admin@example.com"))
                .thenReturn(new LocalUserPrincipal(
                        "user-1", "Admin", "admin@example.com", "subject-1", "active", false));
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(token(true, Map.of("roles", List.of("super_admin")))));

        filter(false).doFilter(request(), new MockHttpServletResponse(), (req, res) -> {
        });

        assertFalse(SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_SUPER_ADMIN")));
    }

    @Test
    void rejectsUnverifiedEmailBeforeResolvingLocalUser() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(token(false, Map.of())));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter(false).doFilter(request(), response, (req, res) -> {
        });

        assertEquals(403, response.getStatus());
        assertEquals("{\"error\":\"email address is not verified\"}", response.getContentAsString());
        verify(identityService, never()).findLinkedUser("subject-1", "admin@example.com");
    }

    @Test
    void requiresEmailVerificationInProductionWhenClaimIsMissing() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(token(null, Map.of())));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter(true).doFilter(request(), response, (req, res) -> {
        });

        assertEquals(403, response.getStatus());
        verify(identityService, never()).findLinkedUser("subject-1", "admin@example.com");
    }

    @Test
    void rejectsUsersWithoutAnActiveLocalAccount() throws Exception {
        when(identityService.findLinkedUser("subject-1", "admin@example.com"))
                .thenThrow(new IdentityForbiddenException("forbidden"));
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(token(true, Map.of())));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter(false).doFilter(request(), response, (req, res) -> {
        });

        assertEquals(403, response.getStatus());
        assertEquals("{\"error\":\"forbidden\"}", response.getContentAsString());
    }

    private LocalIdentityFilter filter(boolean production) {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("app.env", production ? "production" : "development");
        return new LocalIdentityFilter(identityService, environment);
    }

    private static MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/api/example");
        return request;
    }

    private static Jwt token(Boolean emailVerified, Map<String, Object> additionalClaims) {
        Jwt.Builder builder = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("subject-1")
                .claim("email", "admin@example.com")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300));
        if (emailVerified != null) {
            builder.claim("email_verified", emailVerified);
        }
        additionalClaims.forEach(builder::claim);
        return builder.build();
    }
}
