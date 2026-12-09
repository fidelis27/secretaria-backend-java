package com.fidelis.secretaria.student.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class StudentTest {
    @Test
    void createsActiveStudent() {
        Student student = Student.create("  Ana Maria  ", " institution-1 ");

        assertEquals("Ana Maria", student.name());
        assertEquals("institution-1", student.institutionId());
        assertEquals("active", student.status());
        assertEquals(32, student.id().length());
    }

    @Test
    void rejectsBlankName() {
        assertThrows(StudentNameRequiredException.class,
                () -> Student.create(" ", "institution-1"));
    }

    @Test
    void rejectsMissingInstitution() {
        assertThrows(StudentInstitutionRequiredException.class,
                () -> Student.create("Ana", " "));
    }
}
