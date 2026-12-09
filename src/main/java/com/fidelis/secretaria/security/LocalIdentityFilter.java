package com.fidelis.secretaria.security;

import java.io.IOException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

public class LocalIdentityFilter extends OncePerRequestFilter {
    private final LocalUserIdentityService identityService;
    private final boolean requireVerifiedEmail;

    public LocalIdentityFilter(LocalUserIdentityService identityService,
            org.springframework.core.env.Environment environment) {
        this.identityService = identityService;
        String configured = environment.getProperty("auth.require-verified-email", "").trim();
        if (configured.isEmpty()) {
            this.requireVerifiedEmail =
                    "production".equalsIgnoreCase(environment.getProperty("app.env", "development").trim());
        } else if ("true".equalsIgnoreCase(configured)) {
            this.requireVerifiedEmail = true;
        } else if ("false".equalsIgnoreCase(configured)) {
            this.requireVerifiedEmail = false;
        } else {
            throw new IllegalArgumentException("AUTH_REQUIRE_VERIFIED_EMAIL must be true or false");
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return "/health".equals(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
            filterChain.doFilter(request, response);
            return;
        }

        Jwt token = jwtAuthentication.getToken();
        String subject = token.getSubject();
        String email = token.getClaimAsString("email");
        if (subject == null || subject.isBlank() || email == null || email.isBlank()) {
            writeError(response, HttpStatus.UNAUTHORIZED, "unauthorized");
            return;
        }

        Object verifiedClaim = token.getClaims().get("email_verified");
        if (Boolean.FALSE.equals(verifiedClaim)
                || (requireVerifiedEmail && !Boolean.TRUE.equals(verifiedClaim))) {
            writeError(response, HttpStatus.FORBIDDEN, "email address is not verified");
            return;
        }

        LocalUserPrincipal user;
        try {
            user = identityService.findLinkedUser(subject, email);
        } catch (IdentityForbiddenException exception) {
            writeError(response, HttpStatus.FORBIDDEN, exception.getMessage());
            return;
        } catch (DataAccessException exception) {
            writeError(response, HttpStatus.FAILED_DEPENDENCY, "database unavailable");
            return;
        }

        if (!"active".equals(user.status())) {
            writeError(response, HttpStatus.FORBIDDEN, "forbidden");
            return;
        }

        boolean superAdmin = user.superAdmin()
                && LocalUserIdentityService.hasSuperAdminRole(token.getClaims());
        LocalUserPrincipal principal = new LocalUserPrincipal(
                user.id(), user.name(), user.email(), user.authSub(), user.status(), superAdmin);
        var authorities = superAdmin
                ? AuthorityUtils.createAuthorityList("ROLE_SUPER_ADMIN")
                : AuthorityUtils.NO_AUTHORITIES;
        var localAuthentication = new UsernamePasswordAuthenticationToken(
                principal, jwtAuthentication.getCredentials(), authorities);
        SecurityContextHolder.getContext().setAuthentication(localAuthentication);
        response.setHeader("Cache-Control", "no-store");
        filterChain.doFilter(request, response);
    }

    private static void writeError(HttpServletResponse response, HttpStatus status, String message)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"" + message + "\"}");
    }
}
