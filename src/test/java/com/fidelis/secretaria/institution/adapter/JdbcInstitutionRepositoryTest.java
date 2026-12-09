package com.fidelis.secretaria.institution.adapter;

import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import com.fidelis.secretaria.institution.domain.Institution;

class JdbcInstitutionRepositoryTest {
    private final JdbcTemplate jdbcTemplate = org.mockito.Mockito.mock(JdbcTemplate.class);
    private final JdbcInstitutionRepository repository = new JdbcInstitutionRepository(jdbcTemplate);

    @Test
    void filtersVisibleInstitutionsByTheUsersGroupMembership() {
        repository.findVisibleToUser("user-42");

        verify(jdbcTemplate).query(
                contains("INNER JOIN member_groups mg ON mg.group_id = g.id"),
                org.mockito.ArgumentMatchers.<RowMapper<Institution>>any(),
                eq("user-42"));
    }

    @Test
    void createsInstitutionWithNullCnpjWhenItIsEmpty() {
        repository.create(new Institution("id-1", "Fatec", "", "active"));

        verify(jdbcTemplate).update(
                eq("INSERT INTO institutions (id, name, cnpj, status) VALUES (?, ?, NULLIF(?, ''), ?)"),
                eq("id-1"),
                eq("Fatec"),
                eq(""),
                eq("active"));
    }
}
