package com.fidelis.secretaria.enrollment.adapter;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionTemplate;

import com.fidelis.secretaria.enrollment.domain.Enrollment;
import com.fidelis.secretaria.enrollment.domain.EnrollmentExceptions.*;
import com.fidelis.secretaria.enrollment.domain.EnrollmentRepository;

@Repository
public class JdbcEnrollmentRepository implements EnrollmentRepository {
    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate transactionTemplate;

    public JdbcEnrollmentRepository(
            JdbcTemplate jdbcTemplate,
            DataSourceTransactionManager transactionManager) {
        this.jdbcTemplate = jdbcTemplate;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public Enrollment create(Enrollment enrollment) {
        jdbcTemplate.update(
                "INSERT INTO enrollments (id, student_id, institution_id, status) VALUES (?, ?, ?, ?)",
                enrollment.id(), enrollment.studentId(), enrollment.institutionId(), enrollment.status());
        return enrollment;
    }

    @Override
    public List<Enrollment> findAll() {
        return jdbcTemplate.query(
                "SELECT id, student_id, institution_id, status, suspension_reason, suspended_at "
                        + "FROM enrollments ORDER BY student_id, id",
                (row, number) -> map(row));
    }

    @Override
    public List<Enrollment> findVisibleToInstitutions(List<String> institutionIds) {
        if (institutionIds.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(",", institutionIds.stream().map(id -> "?").toList());
        return jdbcTemplate.query(
                "SELECT id, student_id, institution_id, status, suspension_reason, suspended_at "
                        + "FROM enrollments WHERE institution_id IN (" + placeholders + ") "
                        + "ORDER BY student_id, id",
                (row, number) -> map(row),
                institutionIds.toArray());
    }

    @Override
    public Optional<Enrollment> findById(String studentId, String enrollmentId) {
        List<Enrollment> rows = jdbcTemplate.query(
                "SELECT id, student_id, institution_id, status, suspension_reason, suspended_at "
                        + "FROM enrollments WHERE id = ? AND student_id = ?",
                (row, number) -> map(row),
                enrollmentId,
                studentId);
        return rows.stream().findFirst();
    }

    @Override
    public Enrollment transfer(String studentId, String enrollmentId, Enrollment destination) {
        return transactionTemplate.execute(status -> {
            int closed = jdbcTemplate.update(
                    "UPDATE enrollments SET status = 'transferred' "
                            + "WHERE id = ? AND student_id = ? AND status = 'active'",
                    enrollmentId,
                    studentId);
            if (closed != 1) {
                throw new SourceEnrollmentNotActiveException();
            }
            create(destination);
            return destination;
        });
    }

    @Override
    public void suspend(String studentId, String enrollmentId, String reason, Instant suspendedAt) {
        int updated = jdbcTemplate.update(
                "UPDATE enrollments SET status = 'suspended', suspension_reason = ?, suspended_at = ? "
                        + "WHERE id = ? AND student_id = ? AND status = 'active'",
                reason,
                Timestamp.from(suspendedAt),
                enrollmentId,
                studentId);
        if (updated != 1) {
            throw new EnrollmentNotActiveException();
        }
    }

    @Override
    public void reopen(String studentId, String enrollmentId) {
        int updated = jdbcTemplate.update(
                "UPDATE enrollments SET status = 'active', suspension_reason = NULL, suspended_at = NULL "
                        + "WHERE id = ? AND student_id = ? AND status = 'suspended'",
                enrollmentId,
                studentId);
        if (updated != 1) {
            throw new EnrollmentNotSuspendedException();
        }
    }

    private static Enrollment map(ResultSet row) throws SQLException {
        Timestamp suspendedAt = row.getTimestamp("suspended_at");
        return new Enrollment(
                row.getString("id"),
                row.getString("student_id"),
                row.getString("institution_id"),
                row.getString("status"),
                row.getString("suspension_reason"),
                suspendedAt == null ? null : suspendedAt.toInstant());
    }
}
