package com.fidelis.secretaria.bootstrap;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class BootstrapSuperAdminRunner implements ApplicationRunner {
    private static final Logger log =
            LoggerFactory.getLogger(BootstrapSuperAdminRunner.class);

    private final JdbcTemplate jdbcTemplate;
    private final String bootstrapEmail;

    public BootstrapSuperAdminRunner(
            JdbcTemplate jdbcTemplate,
            @Value("${bootstrap.super-admin-email:}") String bootstrapEmail) {
        this.jdbcTemplate = jdbcTemplate;
        this.bootstrapEmail = bootstrapEmail == null
                ? ""
                : bootstrapEmail.trim().toLowerCase(Locale.ROOT);
    }

    @Override
    public void run(ApplicationArguments args) {
        if (bootstrapEmail.isEmpty()) {
            return;
        }

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE super_admin = TRUE",
                Integer.class);
        if (count != null && count > 0) {
            return;
        }

        List<String> matching = jdbcTemplate.queryForList(
                "SELECT id FROM users WHERE email = ?",
                String.class,
                bootstrapEmail);
        if (!matching.isEmpty()) {
            jdbcTemplate.update(
                    "UPDATE users SET super_admin = TRUE, status = 'active' WHERE email = ?",
                    bootstrapEmail);
            log.info("Promoted bootstrap superadmin");
            return;
        }

        String id = UUID.randomUUID().toString().replace("-", "");
        jdbcTemplate.update(
                "INSERT INTO users (id, name, email, status, super_admin) "
                        + "VALUES (?, 'Bootstrap Super Admin', ?, 'active', TRUE)",
                id,
                bootstrapEmail);
        log.info("Created bootstrap superadmin");
    }
}
