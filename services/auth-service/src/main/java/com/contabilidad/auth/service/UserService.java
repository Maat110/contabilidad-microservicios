package com.contabilidad.auth.service;

import com.contabilidad.auth.entity.User;
import java.util.Optional;

public interface UserService {
    User registerUser(String email, String password, String role);
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
}