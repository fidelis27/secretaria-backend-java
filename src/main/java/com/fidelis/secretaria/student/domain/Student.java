package com.fidelis.secretaria.student.domain;

import java.util.UUID;

public record Student(String id, String name, String institutionId, String status) {
    public static Student create(String name, String institutionId) {
        String normalizedName = name == null ? "" : name.trim();
        if (normalizedName.isEmpty()) {
            throw new StudentNameRequiredException();
        }
        String normalizedInstitutionId = institutionId == null ? "" : institutionId.trim();
        if (normalizedInstitutionId.isEmpty()) {
            throw new StudentInstitutionRequiredException();
        }
        return new Student(UUID.randomUUID().toString().replace("-", ""), normalizedName,
                normalizedInstitutionId, "active");
    }
}
