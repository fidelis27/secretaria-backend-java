package com.fidelis.secretaria.student.domain;

import java.util.List;

public interface StudentRepository {
    Student create(Student student);

    List<Student> findAll();

    List<Student> findVisibleToInstitutions(List<String> institutionIds);
}
