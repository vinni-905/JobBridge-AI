package com.jobbridge.backend.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jobbridge.backend.entity.User;
import com.jobbridge.backend.entity.UserRole;
import com.jobbridge.backend.repository.UserRepository;

@Service
public class AdminBootstrapService {

    private static final int MIN_PASSWORD_LENGTH = 12;
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrapService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void bootstrap(String email, String password) {

        if (email == null || email.isBlank()
                || email.length() > 254
                || !email.contains("@")) {
            throw new IllegalArgumentException(
                    "A valid administrator email is required."
            );
        }

        if (password == null
                || password.length() < MIN_PASSWORD_LENGTH
                || password.getBytes(StandardCharsets.UTF_8).length
                        > MAX_PASSWORD_BYTES) {
            throw new IllegalArgumentException(
                    "Administrator password must contain at least 12 characters and no more than 72 UTF-8 bytes."
            );
        }

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        User existingUser = userRepository
                .findByEmailIgnoreCase(normalizedEmail)
                .orElse(null);

        if (existingUser != null) {

            if (!passwordEncoder.matches(
                    password,
                    existingUser.getPasswordHash())) {
                throw new IllegalStateException(
                        "The configured administrator email already exists, but the supplied password does not match. No role change was made."
                );
            }

            if (existingUser.getRole() != UserRole.ADMIN) {
                existingUser.setRole(UserRole.ADMIN);
                userRepository.saveAndFlush(existingUser);
            }

            return;
        }

        User administrator = new User();
        administrator.setEmail(normalizedEmail);
        administrator.setPasswordHash(
                passwordEncoder.encode(password)
        );
        administrator.setRole(UserRole.ADMIN);

        userRepository.saveAndFlush(administrator);
    }
}