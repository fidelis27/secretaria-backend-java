package com.fidelis.secretaria.migrations;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class MigrationRunnerTest {
    @Test
    void splitsStatementsWithoutBreakingQuotedSemicolonsOrComments() {
        List<String> statements = MigrationRunner.splitStatements("""
                -- first statement
                INSERT INTO audit_events (payload) VALUES ('{"value":"a;b"}');
                /* comment ; */
                UPDATE `groups` SET name = "a;b"; # final comment
                """);

        assertEquals(2, statements.size());
        assertEquals("INSERT INTO audit_events (payload) VALUES ('{\"value\":\"a;b\"}')", statements.get(0));
        assertEquals("UPDATE `groups` SET name = \"a;b\"", statements.get(1));
    }

    @Test
    void supportsEscapedQuotesAndTrailingStatements() {
        List<String> statements = MigrationRunner.splitStatements("INSERT INTO t VALUES ('it''s; ok'); SELECT 1");

        assertEquals(List.of("INSERT INTO t VALUES ('it''s; ok')", "SELECT 1"), statements);
    }
}
