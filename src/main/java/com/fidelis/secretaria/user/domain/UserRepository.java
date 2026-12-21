package com.fidelis.secretaria.user.domain;

import java.util.List;
import java.util.Optional;

public interface UserRepository {
    User create(User user);

    List<User> findAll();

    Optional<User> findById(String id);

    User update(User user);

    int countActiveSuperAdmins();
}
