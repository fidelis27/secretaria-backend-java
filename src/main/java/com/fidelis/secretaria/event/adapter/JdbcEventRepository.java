package com.fidelis.secretaria.event.adapter;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fidelis.secretaria.event.domain.DomainEvent;
import com.fidelis.secretaria.event.domain.EventRepository;

@Repository
public class JdbcEventRepository implements EventRepository {
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;

    public JdbcEventRepository(
            JdbcTemplate jdbcTemplate,
            ObjectMapper objectMapper,
            DataSourceTransactionManager transactionManager) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public void save(DomainEvent event) {
        transactionTemplate.executeWithoutResult(status -> {
            jdbcTemplate.update(
                    "INSERT INTO audit_events "
                            + "(event_id, event_type, version, source, correlation_id, occurred_at, payload) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                    event.eventId(),
                    event.type(),
                    event.version(),
                    event.source(),
                    event.correlationId(),
                    Timestamp.from(event.occurredAt()),
                    encodePayload(event.payload()));

            for (String institutionId : event.institutionIds()) {
                jdbcTemplate.update(
                        "INSERT INTO audit_event_institutions (event_id, institution_id) "
                                + "VALUES (?, ?)",
                        event.eventId(),
                        institutionId);
            }
        });
    }

    @Override
    public List<DomainEvent> findAll(int limit) {
        return query(
                "SELECT ae.event_id, ae.event_type, ae.version, ae.source, ae.correlation_id, "
                        + "ae.occurred_at, ae.payload "
                        + "FROM audit_events ae ORDER BY ae.occurred_at DESC, ae.event_id DESC LIMIT ?",
                limit);
    }

    @Override
    public List<DomainEvent> findVisibleToInstitutions(List<String> institutionIds, int limit) {
        if (institutionIds.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(",", institutionIds.stream().map(id -> "?").toList());
        Object[] args = new Object[institutionIds.size() + 1];
        institutionIds.toArray(args);
        args[institutionIds.size()] = limit;
        return query(
                "SELECT DISTINCT ae.event_id, ae.event_type, ae.version, ae.source, "
                        + "ae.correlation_id, ae.occurred_at, ae.payload "
                        + "FROM audit_events ae "
                        + "INNER JOIN audit_event_institutions aei ON aei.event_id = ae.event_id "
                        + "WHERE aei.institution_id IN (" + placeholders + ") "
                        + "ORDER BY ae.occurred_at DESC, ae.event_id DESC LIMIT ?",
                args);
    }

    private List<DomainEvent> query(String sql, Object... args) {
        List<DomainEvent> events = jdbcTemplate.query(sql, (row, number) -> map(row), args);
        List<DomainEvent> result = new ArrayList<>(events.size());
        for (DomainEvent event : events) {
            result.add(new DomainEvent(
                    event.eventId(),
                    event.type(),
                    event.version(),
                    event.source(),
                    event.correlationId(),
                    findInstitutionIds(event.eventId()),
                    event.occurredAt(),
                    event.payload()));
        }
        return result;
    }

    private List<String> findInstitutionIds(String eventId) {
        return jdbcTemplate.queryForList(
                "SELECT institution_id FROM audit_event_institutions WHERE event_id = ? "
                        + "ORDER BY institution_id",
                String.class,
                eventId);
    }

    private DomainEvent map(ResultSet row) throws SQLException {
        Timestamp occurredAt = row.getTimestamp("occurred_at");
        JsonNode payload;
        try {
            payload = objectMapper.readTree(row.getString("payload"));
        } catch (JsonProcessingException exception) {
            throw new SQLException("could not decode event payload", exception);
        }
        return new DomainEvent(
                row.getString("event_id"),
                row.getString("event_type"),
                row.getInt("version"),
                row.getString("source"),
                row.getString("correlation_id"),
                new ArrayList<>(),
                occurredAt == null ? Instant.now() : occurredAt.toInstant(),
                payload);
    }

    private String encodePayload(JsonNode payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("could not encode event payload", exception);
        }
    }
}
