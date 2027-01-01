package com.jobbridge.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.Duration;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.jobbridge.backend.entity.User;
import com.jobbridge.backend.entity.UserRole;

class JwtTokenServiceTests {

    private JwtTokenService jwtTokenService;
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setUp() {
        byte[] testKey = new byte[32];

        for (int i = 0; i < testKey.length; i++) {
            testKey[i] = (byte) (i + 1);
        }

        SecretKey secretKey =
                new SecretKeySpec(testKey, "HmacSHA256");

        JwtEncoder encoder = NimbusJwtEncoder
                .withSecretKey(secretKey)
                .algorithm(MacAlgorithm.HS256)
                .build();

        jwtDecoder = NimbusJwtDecoder
                .withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        jwtTokenService = new JwtTokenService(encoder);
    }

    @Test
    void shouldGenerateAndVerifyAccessToken() {

        User user = new User();
        user.setId(42L);
        user.setEmail("test@example.com");
        user.setRole(UserRole.USER);

        String token = jwtTokenService.generateAccessToken(user);

        assertNotNull(token);

        Jwt decodedToken = jwtDecoder.decode(token);

        assertEquals("42", decodedToken.getSubject());
        assertEquals("test@example.com",
                decodedToken.getClaimAsString("email"));
        assertEquals("USER",
                decodedToken.getClaimAsString("role"));
        assertEquals("https://jobbridge-ai", decodedToken.getIssuer().toString());

        assertEquals(
                Duration.ofMinutes(15).toSeconds(),
                Duration.between(
                        decodedToken.getIssuedAt(),
                        decodedToken.getExpiresAt()
                ).toSeconds()
        );
    }
}