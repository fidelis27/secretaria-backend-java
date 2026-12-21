package com.fidelis.secretaria.user.application;

import java.util.List;

import org.springframework.stereotype.Service;

import com.fidelis.secretaria.user.domain.User;
import com.fidelis.secretaria.user.domain.UserExceptions.*;
import com.fidelis.secretaria.user.domain.UserRepository;

@Service
public class UserService {
    private final UserRepository repository;

    public UserService(UserRepository repository) {
        this.repository = repository;
    }

    public User create(String name, String email, boolean superAdmin) {
        return repository.create(User.create(name, email, superAdmin));
    }

    public List<User> listAll() {
        return repository.findAll();
    }

    public User update(String id, String name, String status) {
        User user = repository.findById(id).orElseThrow(UserNotFoundException::new);
        if (name != null) {
            user = user.withName(name);
        }
        if (status != null) {
            user = user.withStatus(status);
        }
        return repository.update(user);
    }

    public int countActiveSuperAdmins() {
        return repository.countActiveSuperAdmins();
    }

    public User findById(String id) {
        return repository.findById(id).orElseThrow(UserNotFoundException::new);
    }
}
