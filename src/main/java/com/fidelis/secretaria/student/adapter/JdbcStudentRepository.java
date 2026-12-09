package com.fidelis.secretaria.student.adapter;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.fidelis.secretaria.student.domain.Student;
import com.fidelis.secretaria.student.domain.StudentRepository;

@Repository
public class JdbcStudentRepository implements StudentRepository {
    private final JdbcTemplate jdbcTemplate;

    public JdbcStudentRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Student create(Student student) {
        jdbcTemplate.update(
                "INSERT INTO students (id, name, institution_id, status) VALUES (?, ?, ?, ?)",
                student.id(), student.name(), student.institutionId(), student.status());
        return student;
    }

    @Override
    public List<Student> findAll() {
        return jdbcTemplate.query(
                "SELECT id, name, institution_id, status FROM students ORDER BY name, id",
                (row, number) -> map(row));
    }

    @Override
    public List<Student> findVisibleToInstitutions(List<String> institutionIds) {
        if (institutionIds.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(",", institutionIds.stream().map(id -> "?").toList());
        return jdbcTemplate.query(
                "SELECT id, name, institution_id, status FROM students "
                        + "WHERE institution_id IN (" + placeholders + ") ORDER BY name, id",
                (row, number) -> map(row),
                institutionIds.toArray());
    }

    private static Student map(java.sql.ResultSet row) throws java.sql.SQLException {
        return new Student(
                row.getString("id"),
                row.getString("name"),
                row.getString("institution_id"),
                row.getString("status"));
    }
}
