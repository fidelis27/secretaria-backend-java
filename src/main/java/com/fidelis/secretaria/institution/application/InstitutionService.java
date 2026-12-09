package com.fidelis.secretaria.institution.application;

import java.util.List;

import org.springframework.stereotype.Service;

import com.fidelis.secretaria.institution.domain.Institution;
import com.fidelis.secretaria.institution.domain.InstitutionRepository;

@Service
public class InstitutionService {
    private final InstitutionRepository repository;

    public InstitutionService(InstitutionRepository repository) {
        this.repository = repository;
    }

    public List<Institution> listAll() {
        return repository.findAll();
    }

    public List<Institution> listVisibleToUser(String userId) {
        return repository.findVisibleToUser(userId);
    }

    public Institution create(String name, String cnpj) {
        Institution institution = Institution.create(name, cnpj);
        repository.create(institution);
        return institution;
    }
}
