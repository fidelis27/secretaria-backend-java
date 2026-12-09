package com.fidelis.secretaria.institution.domain;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record Institution(String id, String name, String cnpj, String status) {
    public static Institution create(String name, String cnpj) {
        String normalizedName = name == null ? "" : name.trim();
        if (normalizedName.isEmpty()) {
            throw new InstitutionNameRequiredException();
        }
        String normalizedCnpj = cnpj == null ? "" : cnpj.trim();
        String id = UUID.randomUUID().toString().replace("-", "");
        return new Institution(id, normalizedName, normalizedCnpj, "active");
    }
}
