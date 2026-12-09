package com.fidelis.secretaria.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class CorsConfigurationTest {
    private final SecurityConfiguration configuration = new SecurityConfiguration();

    @Test
    void allowsConfiguredOriginsInProduction() {
        var source = configuration.corsConfigurationSource(
                "https://school.example, https://admin.example", "production");

        assertEquals(
                "https://school.example",
                source.getCorsConfiguration(request()).checkOrigin("https://school.example"));
        assertNull(source.getCorsConfiguration(request()).checkOrigin("http://localhost:3000"));
    }

    @Test
    void allowsLoopbackOriginsOutsideProduction() {
        var source = configuration.corsConfigurationSource("", "development");

        assertEquals(
                "http://localhost:3000",
                source.getCorsConfiguration(request()).checkOrigin("http://localhost:3000"));
        assertEquals(
                "https://127.0.0.1:5173",
                source.getCorsConfiguration(request()).checkOrigin("https://127.0.0.1:5173"));
    }

    private static MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/institutions");
        return request;
    }
}
