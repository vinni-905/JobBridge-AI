package com.jobbridge.backend.controller;

import com.jobbridge.backend.dto.AuthResponse;
import com.jobbridge.backend.dto.AuthUserResponse;
import com.jobbridge.backend.dto.LoginRequest;
import com.jobbridge.backend.dto.RegisterRequest;
import com.jobbridge.backend.entity.User;
import com.jobbridge.backend.repository.UserRepository;
import com.jobbridge.backend.service.AuthRateLimitService;
import com.jobbridge.backend.service.AuthService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final AuthRateLimitService rateLimitService;

    public AuthController(
            AuthService authService,
            UserRepository userRepository,
            AuthRateLimitService rateLimitService) {

        this.authService = authService;
        this.userRepository = userRepository;
        this.rateLimitService = rateLimitService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest servletRequest) {

        rateLimitService.reserveRegistrationAttempt(
                servletRequest.getRemoteAddr()
        );

        AuthResponse response = authService.register(
                request.email(),
                request.password()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest) {

        AuthResponse response = rateLimitService.login(
                request.email(),
                request.password(),
                servletRequest.getRemoteAddr()
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    public ResponseEntity<AuthUserResponse> getCurrentUser(
            @AuthenticationPrincipal Jwt jwt) {

        final Long userId;

        try {
            userId = Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        User user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        return ResponseEntity.ok(
                new AuthUserResponse(
                        user.getId(),
                        user.getEmail(),
                        user.getRole().name()
                )
        );
    }
}