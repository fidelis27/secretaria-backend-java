package com.fidelis.secretaria.institution.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class InstitutionTest {
    @Test
    void createsActiveInstitutionWithNormalizedFields() {
        Institution institution = Institution.create("  Fatec Campinas  ", " 123 ");

        assertTrue(institution.id().matches("[0-9a-f]{32}"));
        assertEquals("Fatec Campinas", institution.name());
        assertEquals("123", institution.cnpj());
        assertEquals("active", institution.status());
    }

    @Test
    void rejectsBlankName() {
        InstitutionNameRequiredException exception = assertThrows(
                InstitutionNameRequiredException.class,
                () -> Institution.create("  ", ""));

        assertEquals("institution name is required", exception.getMessage());
    }
}
