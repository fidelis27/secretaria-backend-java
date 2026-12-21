package com.fidelis.secretaria.group.domain;

import java.util.UUID;
import com.fidelis.secretaria.group.domain.GroupExceptions.*;

public record Group(String id, String institutionId, String name, String institutionName) {
    public static Group create(String institutionId, String name) {
        String normalizedInstitutionId = institutionId == null ? "" : institutionId.trim();
        if (normalizedInstitutionId.isEmpty()) {
            throw new GroupInstitutionRequiredException();
        }
        String normalizedName = name == null ? "" : name.trim();
        if (normalizedName.isEmpty()) {
            throw new GroupNameRequiredException();
        }
        return new Group(UUID.randomUUID().toString().replace("-", ""), normalizedInstitutionId,
                normalizedName, null);
    }
}
