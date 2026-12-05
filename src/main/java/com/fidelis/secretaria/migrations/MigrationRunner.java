package com.fidelis.secretaria.migrations;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class MigrationRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(MigrationRunner.class);
    private static final String MIGRATION_PATTERN = "classpath*:db/migration/*.sql";
    private static final Set<String> PRODUCTION_SEEDS = Set.of(
            "004_seed_demo_super_admin.sql",
            "006_seed_demo_institution.sql",
            "007_promote_owner_super_admin.sql");
    private static final Set<Integer> ALREADY_APPLIED_ERROR_CODES = Set.of(1050, 1060, 1061, 1068, 1826);

    private final JdbcTemplate jdbcTemplate;
    private final ResourcePatternResolver resourceResolver;
    private final TransactionTemplate transactionTemplate;
    private final boolean production;

    public MigrationRunner(
            JdbcTemplate jdbcTemplate,
            ResourcePatternResolver resourceResolver,
            DataSourceTransactionManager transactionManager,
            @Value("${app.env:development}") String appEnv) {
        this.jdbcTemplate = jdbcTemplate;
        this.resourceResolver = resourceResolver;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.production = "production".equalsIgnoreCase(appEnv.trim());
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS schema_migrations (
                    version VARCHAR(255) NOT NULL PRIMARY KEY,
                    applied_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """);

        Resource[] resources = resourceResolver.getResources(MIGRATION_PATTERN);
        List<Resource> migrations = new ArrayList<>(List.of(resources));
        migrations.sort(Comparator.comparing(resource -> resource.getFilename()));
        for (Resource migration : migrations) {
            String filename = migration.getFilename();
            if (production && PRODUCTION_SEEDS.contains(filename)) {
                continue;
            }
            applyIfNeeded(migration, filename);
        }
    }

    private void applyIfNeeded(Resource migration, String filename) throws IOException {
        Integer applied = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM schema_migrations WHERE version = ?",
                Integer.class,
                filename);
        if (applied != null && applied > 0) {
            return;
        }

        String sql;
        try (var input = migration.getInputStream()) {
            sql = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        transactionTemplate.executeWithoutResult(status -> {
            for (String statement : splitStatements(sql)) {
                try {
                    jdbcTemplate.execute(statement);
                } catch (DataAccessException exception) {
                    if (isAlreadyAppliedStatement(exception)) {
                        log.warn("Skipping already-applied statement in migration {}", filename, exception);
                        continue;
                    }
                    throw new IllegalStateException("Could not apply migration " + filename, exception);
                }
            }
            jdbcTemplate.update("INSERT INTO schema_migrations (version) VALUES (?)", filename);
        });
        log.info("Applied database migration {}", filename);
    }

    static List<String> splitStatements(String sql) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        char quote = 0;
        boolean lineComment = false;
        boolean blockComment = false;

        for (int index = 0; index < sql.length(); index++) {
            char character = sql.charAt(index);
            char next = index + 1 < sql.length() ? sql.charAt(index + 1) : 0;

            if (lineComment) {
                if (character == '\n') {
                    lineComment = false;
                    current.append(character);
                }
                continue;
            }
            if (blockComment) {
                if (character == '*' && next == '/') {
                    blockComment = false;
                    index++;
                }
                continue;
            }
            if (quote != 0) {
                current.append(character);
                if (character == '\\' && next != 0) {
                    current.append(next);
                    index++;
                } else if (character == quote) {
                    if (next == quote) {
                        current.append(next);
                        index++;
                    } else {
                        quote = 0;
                    }
                }
                continue;
            }
            if ((character == '-' && next == '-') || character == '#') {
                if (character == '-') {
                    index++;
                }
                lineComment = true;
            } else if (character == '/' && next == '*') {
                blockComment = true;
                index++;
            } else if (character == '\'' || character == '"' || character == '`') {
                quote = character;
                current.append(character);
            } else if (character == ';') {
                addStatement(statements, current);
            } else {
                current.append(character);
            }
        }
        addStatement(statements, current);
        return statements;
    }

    private static void addStatement(List<String> statements, StringBuilder current) {
        String statement = current.toString().trim();
        if (!statement.isEmpty()) {
            statements.add(statement);
        }
        current.setLength(0);
    }

    private static boolean isAlreadyAppliedStatement(DataAccessException exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof SQLException sqlException
                    && ALREADY_APPLIED_ERROR_CODES.contains(sqlException.getErrorCode())) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }
}
