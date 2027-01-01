package com.jobbridge.backend.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.jobbridge.backend.dto.AuthResponse;
import com.jobbridge.backend.dto.AuthUserResponse;
import com.jobbridge.backend.entity.User;
import com.jobbridge.backend.entity.UserRole;
import com.jobbridge.backend.repository.UserRepository;

@Service
public class AuthService {

    private static final int BCRYPT_MAX_BYTES = 72;
    private static final int MIN_PASSWORD_LENGTH = 12;

    private static final String DUMMY_PASSWORD =
            "jobbridge-dummy-password-timing-protection";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final String dummyPasswordHash;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;

        // Generated once at application startup, not on every login.
        this.dummyPasswordHash = passwordEncoder.encode(DUMMY_PASSWORD);
    }

    public AuthResponse register(String email, String password) {

        String normalizedEmail = normalizeEmail(email);
        validateRegistrationPassword(password);

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new EmailAlreadyRegisteredException();
        }

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(UserRole.USER);

        try {
            user = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
                throw new EmailAlreadyRegisteredException();
            }
            throw exception;
        }

        return createAuthResponse(user);
    }

    public AuthResponse login(String email, String password) {

        if (password == null || password.isBlank()
                || password.getBytes(StandardCharsets.UTF_8).length
                        > BCRYPT_MAX_BYTES) {
            throw new InvalidCredentialsException();
        }

        String normalizedEmail = normalizeEmail(email);

        Optional<User> candidate = userRepository
                .findByEmailIgnoreCase(normalizedEmail);

        // Always perform BCrypt verification, including when the
        // requested account does not exist.
        String passwordHash = candidate
                .map(User::getPasswordHash)
                .orElse(dummyPasswordHash);

        boolean passwordMatches =
                passwordEncoder.matches(password, passwordHash);

        if (candidate.isEmpty() || !passwordMatches) {
            throw new InvalidCredentialsException();
        }

        return createAuthResponse(candidate.orElseThrow());
    }

    private String normalizeEmail(String email) {

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required.");
        }

        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void validateRegistrationPassword(String password) {

        if (password == null
                || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Password must contain at least 12 characters."
            );
        }

        int passwordBytes =
                password.getBytes(StandardCharsets.UTF_8).length;

        if (passwordBytes > BCRYPT_MAX_BYTES) {
            throw new IllegalArgumentException(
                    "Password must not exceed 72 UTF-8 bytes."
            );
        }
    }

    private AuthResponse createAuthResponse(User user) {

        String token = jwtTokenService.generateAccessToken(user);

        AuthUserResponse userResponse = new AuthUserResponse(
                user.getId(),
                user.getEmail(),
                user.getRole().name()
        );

        return new AuthResponse(
                token,
                "Bearer",
                jwtTokenService.getAccessTokenLifetimeSeconds(),
                userResponse
        );
    }
}