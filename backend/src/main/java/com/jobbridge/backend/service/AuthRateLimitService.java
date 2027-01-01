package com.jobbridge.backend.service;

import com.jobbridge.backend.dto.AuthResponse;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import java.util.Locale;

import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthRateLimitService {

    private static final int EMAIL_LIMIT = 10;
    private static final int IP_LIMIT = 100;
    private static final int REGISTRATION_IP_LIMIT = 20;

    private static final String ENSURE_ROW_SQL = """
        INSERT INTO auth_login_rate_limits
            (identifier_type, identifier_hash,
             window_started_at, attempt_count, updated_at)
        VALUES (?, ?, UTC_TIMESTAMP(6), 0, UTC_TIMESTAMP(6))
        ON DUPLICATE KEY UPDATE attempt_count = attempt_count
        """;

    private static final String LOCK_COUNT_SQL = """
        SELECT CASE
            WHEN window_started_at >
                 UTC_TIMESTAMP(6) - INTERVAL 15 MINUTE
            THEN attempt_count
            ELSE 0
        END
        FROM auth_login_rate_limits
        WHERE identifier_type = ?
          AND identifier_hash = ?
        FOR UPDATE
        """;

    private static final String RECORD_FAILURE_SQL = """
        UPDATE auth_login_rate_limits
        SET
            attempt_count = CASE
                WHEN window_started_at <=
                     UTC_TIMESTAMP(6) - INTERVAL 15 MINUTE
                THEN 1
                ELSE attempt_count + 1
            END,
            window_started_at = CASE
                WHEN window_started_at <=
                     UTC_TIMESTAMP(6) - INTERVAL 15 MINUTE
                THEN UTC_TIMESTAMP(6)
                ELSE window_started_at
            END,
            updated_at = UTC_TIMESTAMP(6)
        WHERE identifier_type = ?
          AND identifier_hash = ?
        """;

    private final JdbcTemplate jdbcTemplate;
    private final SecretKey signingKey;
    private final AuthService authService;

    public AuthRateLimitService(
            JdbcTemplate jdbcTemplate,
            SecretKey jwtSecretKey,
            AuthService authService) {

        this.jdbcTemplate = jdbcTemplate;
        this.signingKey = jwtSecretKey;
        this.authService = authService;
    }

    @Transactional(noRollbackFor = InvalidCredentialsException.class)
    public AuthResponse login(
            String email,
            String password,
            String clientIp) {

        String emailHash = hashIdentifier(
                "EMAIL",
                email.trim().toLowerCase(Locale.ROOT)
        );

        String ipHash = hashIdentifier(
                "IP",
                normalizeIp(clientIp)
        );

        ensureRow("EMAIL", emailHash);
        ensureRow("IP", ipHash);

        // Consistent lock order prevents email/IP lock cycles.
        int emailAttempts = lockAttemptCount("EMAIL", emailHash);
        int ipAttempts = lockAttemptCount("IP", ipHash);

        if (emailAttempts >= EMAIL_LIMIT || ipAttempts >= IP_LIMIT) {
            throw new LoginRateLimitExceededException();
        }

        try {
            return authService.login(email, password);

        } catch (InvalidCredentialsException exception) {

            recordFailure("EMAIL", emailHash);
            recordFailure("IP", ipHash);

            throw exception;
        }
    }

    /**
     * Reserves one registration attempt.
     * The transaction commits before AuthController invokes AuthService.
     */
    @Transactional
    public void reserveRegistrationAttempt(String clientIp) {

        String ipHash = hashIdentifier(
                "REGISTER_IP",
                normalizeIp(clientIp)
        );

        ensureRow("REGISTER_IP", ipHash);

        int attempts = lockAttemptCount("REGISTER_IP", ipHash);

        if (attempts >= REGISTRATION_IP_LIMIT) {
            throw new LoginRateLimitExceededException(
                    "Too many registration attempts. Please try again in 15 minutes."
            );
        }

        recordFailure("REGISTER_IP", ipHash);
    }

    private void ensureRow(String type, String hash) {
        jdbcTemplate.update(ENSURE_ROW_SQL, type, hash);
    }

    private int lockAttemptCount(String type, String hash) {

        Integer count = jdbcTemplate.queryForObject(
                LOCK_COUNT_SQL,
                Integer.class,
                type,
                hash
        );

        return count == null ? 0 : count;
    }

    private void recordFailure(String type, String hash) {
        jdbcTemplate.update(RECORD_FAILURE_SQL, type, hash);
    }

    private String normalizeIp(String ip) {
        return ip == null || ip.isBlank()
                ? "unknown"
                : ip.trim();
    }

    private String hashIdentifier(String type, String value) {

        try {
            byte[] keyBytes = signingKey.getEncoded();

            if (keyBytes == null || keyBytes.length < 32) {
                throw new IllegalStateException(
                        "JWT signing key is unavailable for rate limiting."
                );
            }

            Mac mac = Mac.getInstance("HmacSHA256");

            mac.init(new SecretKeySpec(keyBytes, "HmacSHA256"));

            byte[] digest = mac.doFinal(
                    ("jobbridge-rate-limit-v1:" + type + ":" + value)
                            .getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(digest);

        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(
                    "Unable to hash rate-limit identifier.",
                    exception
            );
        }
    }

    @Scheduled(fixedDelay = 3600000, initialDelay = 600000)
    @Transactional
    public void removeExpiredRecords() {

        jdbcTemplate.update("""
            DELETE FROM auth_login_rate_limits
            WHERE updated_at <
                UTC_TIMESTAMP(6) - INTERVAL 1 DAY
            """);
    }
}