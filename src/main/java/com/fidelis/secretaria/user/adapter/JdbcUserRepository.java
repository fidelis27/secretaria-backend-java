package com.fidelis.secretaria.user.adapter;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.fidelis.secretaria.user.domain.User;
import com.fidelis.secretaria.user.domain.UserRepository;

@Repository
public class JdbcUserRepository implements UserRepository {
    private final JdbcTemplate jdbcTemplate;

    public JdbcUserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public User create(User user) {
        jdbcTemplate.update(
                "INSERT INTO users (id, name, email, status, super_admin) VALUES (?, ?, ?, ?, ?)",
                user.id(),
                user.name(),
                user.email(),
                user.status(),
                user.superAdmin());
        return user;
    }

    @Override
    public List<User> findAll() {
        return jdbcTemplate.query(
                "SELECT id, name, email, auth_sub, status, super_admin FROM users "
                        + "ORDER BY name, id",
                (row, number) -> map(row));
    }

    @Override
    public Optional<User> findById(String id) {
        List<User> users = jdbcTemplate.query(
                "SELECT id, name, email, auth_sub, status, super_admin FROM users WHERE id = ?",
                (row, number) -> map(row),
                id);
        return users.stream().findFirst();
    }

    @Override
    public User update(User user) {
        jdbcTemplate.update(
                "UPDATE users SET name = ?, status = ? WHERE id = ?",
                user.name(),
                user.status(),
                user.id());
        return user;
    }

    @Override
    public int countActiveSuperAdmins() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE super_admin = TRUE AND status = 'active'",
                Integer.class);
        return count == null ? 0 : count;
    }

    private static User map(ResultSet row) throws SQLException {
        return new User(
                row.getString("id"),
                row.getString("name"),
                row.getString("email"),
                row.getString("auth_sub"),
                row.getString("status"),
                row.getBoolean("super_admin"));
    }
}
