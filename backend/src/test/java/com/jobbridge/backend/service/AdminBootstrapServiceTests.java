package com.jobbridge.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

import com.jobbridge.backend.entity.User;
import com.jobbridge.backend.entity.UserRole;
import com.jobbridge.backend.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AdminBootstrapServiceTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AdminBootstrapService service;

    @BeforeEach
    void setUp() {
        service = new AdminBootstrapService(
                userRepository,
                passwordEncoder
        );
    }

    @Test
    void shouldCreateNewAdministratorWithHashedPassword() {

        when(userRepository.findByEmailIgnoreCase(
                "admin@example.com"))
                .thenReturn(Optional.empty());

        when(passwordEncoder.encode("StrongAdminPass123!"))
                .thenReturn("bcrypt-hash");

        when(userRepository.saveAndFlush(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.bootstrap(
                " Admin@Example.com ",
                "StrongAdminPass123!"
        );

        ArgumentCaptor<User> captor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).saveAndFlush(captor.capture());

        User administrator = captor.getValue();

        assertEquals("admin@example.com", administrator.getEmail());
        assertEquals(UserRole.ADMIN, administrator.getRole());
        assertEquals("bcrypt-hash", administrator.getPasswordHash());

        verify(passwordEncoder).encode("StrongAdminPass123!");
    }

    @Test
    void shouldPromoteExistingAccountWhenPasswordMatches() {

        User existing = new User();
        existing.setEmail("admin@example.com");
        existing.setPasswordHash("existing-hash");
        existing.setRole(UserRole.USER);

        when(userRepository.findByEmailIgnoreCase(
                "admin@example.com"))
                .thenReturn(Optional.of(existing));

        when(passwordEncoder.matches(
                "StrongAdminPass123!",
                "existing-hash"))
                .thenReturn(true);

        service.bootstrap(
                "admin@example.com",
                "StrongAdminPass123!"
        );

        assertEquals(UserRole.ADMIN, existing.getRole());

        verify(userRepository).saveAndFlush(existing);
        verify(passwordEncoder, never())
                .encode(any());
    }

    @Test
    void shouldNotPromoteAccountWhenPasswordDoesNotMatch() {

        User existing = new User();
        existing.setEmail("admin@example.com");
        existing.setPasswordHash("existing-hash");
        existing.setRole(UserRole.USER);

        when(userRepository.findByEmailIgnoreCase(
                "admin@example.com"))
                .thenReturn(Optional.of(existing));

        when(passwordEncoder.matches(
                "WrongAdminPassword123!",
                "existing-hash"))
                .thenReturn(false);

        assertThrows(
                IllegalStateException.class,
                () -> service.bootstrap(
                        "admin@example.com",
                        "WrongAdminPassword123!"
                )
        );

        assertEquals(UserRole.USER, existing.getRole());

        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void shouldRejectWeakAdministratorPassword() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.bootstrap(
                        "admin@example.com",
                        "short"
                )
        );

        verify(userRepository, never()).saveAndFlush(any());
    }
}