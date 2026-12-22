package com.fidelis.secretaria.security;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import com.fidelis.secretaria.observability.ObservabilityFilter;

@Configuration
public class SecurityConfiguration {
    @Bean
    LocalIdentityFilter localIdentityFilter(LocalUserIdentityService identityService, Environment environment) {
        return new LocalIdentityFilter(identityService, environment);
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${cors.origins:}") String configuredOrigins,
            @Value("${app.env:development}") String appEnv) {
        CorsConfiguration cors = new CorsConfiguration();
        List<String> origins = Arrays.stream(configuredOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();
        if (!origins.isEmpty()) {
            cors.setAllowedOrigins(origins);
        }
        if (!"production".equalsIgnoreCase(appEnv.trim())) {
            cors.setAllowedOriginPatterns(List.of(
                    "http://localhost:*",
                    "https://localhost:*",
                    "http://127.0.0.1:*",
                    "https://127.0.0.1:*"));
        }
        cors.setAllowedMethods(List.of("GET", "POST", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of(
                "Authorization", "Content-Type", "Sec-WebSocket-Protocol", "x-correlation-id"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }

    @Bean
    JwtDecoder jwtDecoder(
            @Value("${oidc.issuer:}") String issuer,
            @Value("${oidc.audience:authenticated}") String audience) {
        String normalizedIssuer = issuer.trim().replaceAll("/+$", "");
        if (normalizedIssuer.isEmpty()) {
            throw new IllegalStateException("OIDC_ISSUER is required");
        }
        if (audience.isBlank()) {
            throw new IllegalStateException("OIDC_AUDIENCE is required");
        }

        NimbusJwtDecoder decoder = NimbusJwtDecoder.withIssuerLocation(normalizedIssuer)
                .jwsAlgorithms(algorithms -> {
                    algorithms.add(SignatureAlgorithm.RS256);
                    algorithms.add(SignatureAlgorithm.ES256);
                })
                .build();
        decoder.setJwtValidator(tokenValidator(normalizedIssuer, audience));
        return decoder;
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            LocalIdentityFilter identityFilter,
            WebSocketBearerFilter webSocketBearerFilter,
            SecurityHeadersFilter securityHeadersFilter,
            RateLimitFilter rateLimitFilter,
            ObservabilityFilter observabilityFilter)
            throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/health").permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(Customizer.withDefaults())
                        .authenticationEntryPoint(jsonUnauthorizedEntryPoint()))
                .addFilterBefore(webSocketBearerFilter, BearerTokenAuthenticationFilter.class)
                .addFilterAfter(identityFilter, BearerTokenAuthenticationFilter.class)
                .addFilterAfter(rateLimitFilter, LocalIdentityFilter.class)
                .addFilterBefore(securityHeadersFilter, BearerTokenAuthenticationFilter.class)
                .addFilterBefore(observabilityFilter, SecurityHeadersFilter.class)
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(jsonUnauthorizedEntryPoint())
                        .accessDeniedHandler((request, response, exception) -> {
                            response.setStatus(HttpStatus.FORBIDDEN.value());
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.getWriter().write("{\"error\":\"forbidden\"}");
                        }));
        return http.build();
    }

    static OAuth2TokenValidator<Jwt> tokenValidator(String issuer, String audience) {
        var issuerValidator = new JwtIssuerValidator(issuer);
        var timestampValidator = new JwtTimestampValidator(Duration.ofSeconds(30));
        OAuth2TokenValidator<Jwt> issuedAtValidator = token -> {
            Instant issuedAt = token.getIssuedAt();
            if (issuedAt == null || !issuedAt.isAfter(Instant.now().plusSeconds(30))) {
                return OAuth2TokenValidatorResult.success();
            }
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Token issued-at time is in the future", null));
        };
        OAuth2TokenValidator<Jwt> audienceValidator = token -> {
            if (token.getAudience().contains(audience)) {
                return OAuth2TokenValidatorResult.success();
            }
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Required audience is missing", null));
        };
        return token -> {
            OAuth2TokenValidatorResult issuerResult = issuerValidator.validate(token);
            if (issuerResult.hasErrors()) {
                return issuerResult;
            }
            OAuth2TokenValidatorResult timestampResult = timestampValidator.validate(token);
            if (timestampResult.hasErrors()) {
                return timestampResult;
            }
            OAuth2TokenValidatorResult issuedAtResult = issuedAtValidator.validate(token);
            if (issuedAtResult.hasErrors()) {
                return issuedAtResult;
            }
            return audienceValidator.validate(token);
        };
    }

    private static AuthenticationEntryPoint jsonUnauthorizedEntryPoint() {
        return (request, response, exception) -> {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write("{\"error\":\"unauthorized\"}");
        };
    }
}
