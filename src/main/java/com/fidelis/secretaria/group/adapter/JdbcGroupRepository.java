package com.fidelis.secretaria.group.adapter;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionTemplate;

import com.fidelis.secretaria.group.domain.Candidate;
import com.fidelis.secretaria.group.domain.Group;
import com.fidelis.secretaria.group.domain.GroupExceptions.*;
import com.fidelis.secretaria.group.domain.GroupRepository;
import com.fidelis.secretaria.group.domain.Membership;

@Repository
public class JdbcGroupRepository implements GroupRepository {
    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate transactionTemplate;

    public JdbcGroupRepository(
            JdbcTemplate jdbcTemplate,
            DataSourceTransactionManager transactionManager) {
        this.jdbcTemplate = jdbcTemplate;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public Group create(Group group) {
        jdbcTemplate.update(
                "INSERT INTO `groups` (id, institution_id, name) VALUES (?, ?, ?)",
                group.id(), group.institutionId(), group.name());
        return findById(group.id()).orElse(group);
    }

    @Override
    public List<Group> findAll() {
        return jdbcTemplate.query(
                "SELECT g.id, g.institution_id, g.name, i.name AS institution_name "
                        + "FROM `groups` g INNER JOIN institutions i ON i.id = g.institution_id "
                        + "ORDER BY i.name, g.name, g.id",
                (row, number) -> mapGroup(row));
    }

    @Override
    public List<Group> findVisibleToInstitutions(List<String> institutionIds) {
        if (institutionIds.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(",", institutionIds.stream().map(id -> "?").toList());
        return jdbcTemplate.query(
                "SELECT g.id, g.institution_id, g.name, i.name AS institution_name "
                        + "FROM `groups` g INNER JOIN institutions i ON i.id = g.institution_id "
                        + "WHERE g.institution_id IN (" + placeholders + ") "
                        + "ORDER BY i.name, g.name, g.id",
                (row, number) -> mapGroup(row),
                institutionIds.toArray());
    }

    @Override
    public Optional<Group> findById(String id) {
        List<Group> groups = jdbcTemplate.query(
                "SELECT g.id, g.institution_id, g.name, i.name AS institution_name "
                        + "FROM `groups` g INNER JOIN institutions i ON i.id = g.institution_id "
                        + "WHERE g.id = ?",
                (row, number) -> mapGroup(row),
                id);
        return groups.stream().findFirst();
    }

    @Override
    public Membership addMembership(Membership membership) {
        try {
            jdbcTemplate.update(
                    "INSERT INTO member_groups (user_id, group_id, role) VALUES (?, ?, ?)",
                    membership.userId(), membership.groupId(), membership.role());
        } catch (DuplicateKeyException exception) {
            throw new DuplicateMembershipException();
        }
        return findMembership(membership.groupId(), membership.userId())
                .orElseThrow(MembershipNotFoundException::new);
    }

    @Override
    public List<Membership> findMemberships(String groupId) {
        return jdbcTemplate.query(
                "SELECT mg.user_id, mg.group_id, g.institution_id, mg.role, u.name, u.email "
                        + "FROM member_groups mg "
                        + "INNER JOIN `groups` g ON g.id = mg.group_id "
                        + "INNER JOIN users u ON u.id = mg.user_id "
                        + "WHERE mg.group_id = ? ORDER BY u.name, mg.user_id",
                (row, number) -> mapMembership(row),
                groupId);
    }

    @Override
    public Membership updateMembershipRole(String groupId, String userId, String role) {
        return transactionTemplate.execute(status -> {
            String currentRole = jdbcTemplate.queryForObject(
                    "SELECT role FROM member_groups WHERE group_id = ? AND user_id = ?",
                    String.class,
                    groupId,
                    userId);
            if (currentRole == null) {
                throw new MembershipNotFoundException();
            }
            if ("admin".equals(currentRole) && !"admin".equals(role)
                    && countAdmins(groupId, userId) == 0) {
                throw new LastAdminRequiredException();
            }
            jdbcTemplate.update(
                    "UPDATE member_groups SET role = ? WHERE group_id = ? AND user_id = ?",
                    role, groupId, userId);
            return findMembership(groupId, userId).orElseThrow(MembershipNotFoundException::new);
        });
    }

    @Override
    public void removeMembership(String groupId, String userId) {
        transactionTemplate.executeWithoutResult(status -> {
            String currentRole = jdbcTemplate.queryForObject(
                    "SELECT role FROM member_groups WHERE group_id = ? AND user_id = ?",
                    String.class,
                    groupId,
                    userId);
            if (currentRole == null) {
                throw new MembershipNotFoundException();
            }
            if ("admin".equals(currentRole) && countAdmins(groupId, userId) == 0) {
                throw new LastAdminRequiredException();
            }
            int deleted = jdbcTemplate.update(
                    "DELETE FROM member_groups WHERE group_id = ? AND user_id = ?",
                    groupId,
                    userId);
            if (deleted != 1) {
                throw new MembershipNotFoundException();
            }
        });
    }

    @Override
    public List<Candidate> findCandidates(String groupId) {
        return jdbcTemplate.query(
                "SELECT u.id, u.name, u.email FROM users u "
                        + "WHERE u.status = 'active' "
                        + "AND NOT EXISTS ("
                        + "SELECT 1 FROM member_groups mg WHERE mg.group_id = ? AND mg.user_id = u.id"
                        + ") ORDER BY u.name, u.id",
                (row, number) -> new Candidate(
                        row.getString("id"),
                        row.getString("name"),
                        row.getString("email")),
                groupId);
    }

    private Optional<Membership> findMembership(String groupId, String userId) {
        List<Membership> memberships = jdbcTemplate.query(
                "SELECT mg.user_id, mg.group_id, g.institution_id, mg.role, u.name, u.email "
                        + "FROM member_groups mg "
                        + "INNER JOIN `groups` g ON g.id = mg.group_id "
                        + "INNER JOIN users u ON u.id = mg.user_id "
                        + "WHERE mg.group_id = ? AND mg.user_id = ?",
                (row, number) -> mapMembership(row),
                groupId,
                userId);
        return memberships.stream().findFirst();
    }

    private int countAdmins(String groupId, String excludedUserId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM member_groups "
                        + "WHERE group_id = ? AND role = 'admin' AND user_id <> ?",
                Integer.class,
                groupId,
                excludedUserId);
        return count == null ? 0 : count;
    }

    private static Group mapGroup(ResultSet row) throws SQLException {
        return new Group(
                row.getString("id"),
                row.getString("institution_id"),
                row.getString("name"),
                row.getString("institution_name"));
    }

    private static Membership mapMembership(ResultSet row) throws SQLException {
        return new Membership(
                row.getString("user_id"),
                row.getString("group_id"),
                row.getString("institution_id"),
                row.getString("role"),
                row.getString("name"),
                row.getString("email"));
    }
}
