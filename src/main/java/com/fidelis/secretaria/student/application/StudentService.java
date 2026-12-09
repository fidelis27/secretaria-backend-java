package com.fidelis.secretaria.student.application;

import java.util.List;

import org.springframework.stereotype.Service;

import com.fidelis.secretaria.student.domain.Student;
import com.fidelis.secretaria.student.domain.StudentRepository;

@Service
public class StudentService {
    private final StudentRepository repository;

    public StudentService(StudentRepository repository) {
        this.repository = repository;
    }

    public Student create(String name, String institutionId) {
        Student student = Student.create(name, institutionId);
        return repository.create(student);
    }

    public List<Student> listAll() {
        return repository.findAll();
    }

    public List<Student> listVisibleToInstitutions(List<String> institutionIds) {
        return repository.findVisibleToInstitutions(institutionIds);
    }
}
