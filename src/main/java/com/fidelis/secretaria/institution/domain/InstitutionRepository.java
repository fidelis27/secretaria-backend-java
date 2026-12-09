package com.fidelis.secretaria.institution.domain;

import java.util.List;

public interface InstitutionRepository {
    List<Institution> findAll();

    List<Institution> findVisibleToUser(String userId);

    void create(Institution institution);
}
