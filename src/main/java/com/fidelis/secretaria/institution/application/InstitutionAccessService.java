package com.fidelis.secretaria.institution.application;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.fidelis.secretaria.security.LocalUserPrincipal;

@Service
public class InstitutionAccessService {
    private final JdbcTemplate jdbcTemplate;

    public InstitutionAccessService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<String> visibleInstitutionIds(LocalUserPrincipal user) {
        if (user.superAdmin()) {
            return List.of();
        }
        return jdbcTemplate.queryForList(
                "SELECT DISTINCT g.institution_id FROM member_groups mg "
                        + "INNER JOIN `groups` g ON g.id = mg.group_id WHERE mg.user_id = ?",
                String.class,
                user.id());
    }

    public boolean canEdit(LocalUserPrincipal user, String institutionId) {
        if (user.superAdmin()) {
            return true;
        }
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM member_groups mg "
                        + "INNER JOIN `groups` g ON g.id = mg.group_id "
                        + "WHERE mg.user_id = ? AND g.institution_id = ? AND mg.role = 'admin'",
                Integer.class,
                user.id(),
                institutionId);
        return count != null && count > 0;
    }

    public boolean canManageGroup(LocalUserPrincipal user, String groupId) {
        if (user.superAdmin()) {
            return true;
        }
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM member_groups WHERE user_id = ? "
                        + "AND group_id = ? AND role = 'admin'",
                Integer.class,
                user.id(),
                groupId);
        return count != null && count > 0;
    }
}
