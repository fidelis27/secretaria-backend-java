package com.fidelis.secretaria.institution.adapter;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.fidelis.secretaria.institution.domain.Institution;
import com.fidelis.secretaria.institution.domain.InstitutionRepository;

@Repository
public class JdbcInstitutionRepository implements InstitutionRepository {
    private static final String SELECT_COLUMNS = "SELECT i.id, i.name, COALESCE(i.cnpj, '') AS cnpj, i.status ";

    private final JdbcTemplate jdbcTemplate;

    public JdbcInstitutionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<Institution> findAll() {
        return jdbcTemplate.query(
                SELECT_COLUMNS + "FROM institutions i ORDER BY i.name, i.id",
                (resultSet, rowNumber) -> new Institution(
                        resultSet.getString("id"),
                        resultSet.getString("name"),
                        resultSet.getString("cnpj"),
                        resultSet.getString("status")));
    }

    @Override
    public List<Institution> findVisibleToUser(String userId) {
        return jdbcTemplate.query(
                SELECT_COLUMNS + """
                        FROM institutions i
                        INNER JOIN `groups` g ON g.institution_id = i.id
                        INNER JOIN member_groups mg ON mg.group_id = g.id
                        WHERE mg.user_id = ?
                        GROUP BY i.id, i.name, i.cnpj, i.status
                        ORDER BY i.name, i.id
                        """,
                (resultSet, rowNumber) -> new Institution(
                        resultSet.getString("id"),
                        resultSet.getString("name"),
                        resultSet.getString("cnpj"),
                        resultSet.getString("status")),
                userId);
    }

    @Override
    public void create(Institution institution) {
        jdbcTemplate.update(
                "INSERT INTO institutions (id, name, cnpj, status) VALUES (?, ?, NULLIF(?, ''), ?)",
                institution.id(),
                institution.name(),
                institution.cnpj(),
                institution.status());
    }
}
