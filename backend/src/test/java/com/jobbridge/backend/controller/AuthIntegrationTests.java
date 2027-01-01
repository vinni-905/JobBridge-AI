package com.jobbridge.backend.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jobbridge.backend.entity.User;
import com.jobbridge.backend.repository.UserRepository;

@SpringBootTest(properties = {
    "JWT_SECRET=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="
})
@AutoConfigureMockMvc
class AuthIntegrationTests {

    private static final String PASSWORD = "SecurePass123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String email;

    @BeforeEach
    void setUp() {
        email = "auth-" + UUID.randomUUID() + "@example.com";
    }

    @AfterEach
    void cleanUp() {
        userRepository.findByEmailIgnoreCase(email)
                .ifPresent(userRepository::delete);
    }

    private String createRequest(String accountEmail, String password) {
        return """
                {
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(accountEmail, password);
    }

    private MvcResult registerAccount(String accountEmail)
            throws Exception {

        return mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(createRequest(accountEmail, PASSWORD)))
                .andReturn();
    }

    @Test
    void shouldRegisterAccountAndStoreHashedPassword() throws Exception {

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(createRequest(email, PASSWORD)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(jsonPath("$.user.email").value(email))
                .andExpect(jsonPath("$.user.role").value("USER"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());

        User savedUser = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow();

        org.junit.jupiter.api.Assertions.assertTrue(
                passwordEncoder.matches(
                        PASSWORD,
                        savedUser.getPasswordHash()
                )
        );

        org.junit.jupiter.api.Assertions.assertNotEquals(
                PASSWORD,
                savedUser.getPasswordHash()
        );
    }

    @Test
    void shouldLoginWithCorrectCredentials() throws Exception {

        MvcResult registration = registerAccount(email);

        org.junit.jupiter.api.Assertions.assertEquals(
                201,
                registration.getResponse().getStatus()
        );

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(createRequest(email, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(jsonPath("$.user.email").value(email));
    }

    @Test
    void shouldRejectIncorrectPassword() throws Exception {

        registerAccount(email);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(createRequest(email, "WrongPassword123!")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Invalid email or password."));
    }

    @Test
    void shouldRejectDuplicateEmailIgnoringCase() throws Exception {

        registerAccount(email);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(createRequest(email.toUpperCase(), PASSWORD)))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldBlockEleventhFailedLoginAttempt() throws Exception {

        registerAccount(email);

        String clientIp = "198.51.100." +
                (1 + Math.floorMod(UUID.randomUUID().hashCode(), 254));

        for (int attempt = 1; attempt <= 10; attempt++) {
            mockMvc.perform(post("/api/auth/login")
                    .with(request -> {
                        request.setRemoteAddr(clientIp);
                        return request;
                    })
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(createRequest(email, "WrongPassword123!")))
                    .andExpect(status().isUnauthorized());
        }

        MvcResult blocked = mockMvc.perform(post("/api/auth/login")
                .with(request -> {
                    request.setRemoteAddr(clientIp);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content(createRequest(email, "WrongPassword123!")))
                .andExpect(status().isTooManyRequests())
                .andReturn();

        org.junit.jupiter.api.Assertions.assertEquals(
                "900",
                blocked.getResponse().getHeader("Retry-After")
        );
    }

    @Test
    void shouldEnforceRateLimitAcrossConcurrentFailedLoginAttempts()
            throws Exception {

        registerAccount(email);

        String clientIp = "198.51.100." +
                (1 + Math.floorMod(UUID.randomUUID().hashCode(), 254));

        int requestCount = 20;

        ExecutorService executor =
                Executors.newFixedThreadPool(requestCount);

        CountDownLatch ready = new CountDownLatch(requestCount);
        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<Integer>> results = new ArrayList<>();

            for (int i = 0; i < requestCount; i++) {

                results.add(executor.submit(() -> {

                    ready.countDown();

                    if (!start.await(15, TimeUnit.SECONDS)) {
                        throw new IllegalStateException(
                                "Timed out waiting to start concurrent requests."
                        );
                    }

                    return mockMvc.perform(post("/api/auth/login")
                            .with(request -> {
                                request.setRemoteAddr(clientIp);
                                return request;
                            })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(createRequest(
                                    email,
                                    "WrongPassword123!"
                            )))
                            .andReturn()
                            .getResponse()
                            .getStatus();
                }));
            }

            org.junit.jupiter.api.Assertions.assertTrue(
                    ready.await(15, TimeUnit.SECONDS),
                    "Not all login requests became ready."
            );

            start.countDown();

            int unauthorized = 0;
            int rateLimited = 0;

            for (Future<Integer> result : results) {

                int responseStatus = result.get(90, TimeUnit.SECONDS);

                if (responseStatus == 401) {
                    unauthorized++;
                } else if (responseStatus == 429) {
                    rateLimited++;
                } else {
                    org.junit.jupiter.api.Assertions.fail(
                            "Unexpected HTTP status: " + responseStatus
                    );
                }
            }

            org.junit.jupiter.api.Assertions.assertEquals(
                    10,
                    unauthorized,
                    "Exactly 10 failed attempts should reach password verification."
            );

            org.junit.jupiter.api.Assertions.assertEquals(
                    10,
                    rateLimited,
                    "The remaining 10 requests should be rate limited."
            );

        } finally {
            start.countDown();
            executor.shutdownNow();
            executor.awaitTermination(15, TimeUnit.SECONDS);
        }
    }

    @Test
    void shouldBlockTwentyFirstRegistrationAttempt() throws Exception {

        String clientIp = "198.51.100." +
                (1 + Math.floorMod(UUID.randomUUID().hashCode(), 254));

        // Attempt 1: create the account successfully.
        mockMvc.perform(post("/api/auth/register")
                .with(request -> {
                    request.setRemoteAddr(clientIp);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content(createRequest(email, PASSWORD)))
                .andExpect(status().isCreated());

        // Attempts 2 through 20: duplicate email attempts.
        for (int attempt = 2; attempt <= 20; attempt++) {

            mockMvc.perform(post("/api/auth/register")
                    .with(request -> {
                        request.setRemoteAddr(clientIp);
                        return request;
                    })
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(createRequest(email, PASSWORD)))
                    .andExpect(status().isConflict());
        }

        // Attempt 21 must be rate limited.
        MvcResult blocked = mockMvc.perform(post("/api/auth/register")
                .with(request -> {
                    request.setRemoteAddr(clientIp);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content(createRequest(email, PASSWORD)))
                .andExpect(status().isTooManyRequests())
                .andReturn();

        org.junit.jupiter.api.Assertions.assertEquals(
                "900",
                blocked.getResponse().getHeader("Retry-After")
        );
    }

    @Test
    void shouldEnforceRegistrationLimitAcrossConcurrentAttempts()
            throws Exception {

        String clientIp = "198.51.100." +
                (1 + Math.floorMod(UUID.randomUUID().hashCode(), 254));

        int requestCount = 30;

        ExecutorService executor =
                Executors.newFixedThreadPool(requestCount);

        CountDownLatch ready = new CountDownLatch(requestCount);
        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<Integer>> results = new ArrayList<>();

            for (int i = 0; i < requestCount; i++) {
                results.add(executor.submit(() -> {

                    ready.countDown();

                    if (!start.await(15, TimeUnit.SECONDS)) {
                        throw new IllegalStateException(
                                "Timed out waiting to start requests."
                        );
                    }

                    return mockMvc.perform(post("/api/auth/register")
                            .with(request -> {
                                request.setRemoteAddr(clientIp);
                                return request;
                            })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(createRequest(email, PASSWORD)))
                            .andReturn()
                            .getResponse()
                            .getStatus();
                }));
            }

            org.junit.jupiter.api.Assertions.assertTrue(
                    ready.await(15, TimeUnit.SECONDS)
            );

            start.countDown();

            int created = 0;
            int duplicate = 0;
            int rateLimited = 0;

            for (Future<Integer> result : results) {
                int responseStatus = result.get(90, TimeUnit.SECONDS);

                if (responseStatus == 201) {
                    created++;
                } else if (responseStatus == 409) {
                    duplicate++;
                } else if (responseStatus == 429) {
                    rateLimited++;
                } else {
                    org.junit.jupiter.api.Assertions.fail(
                            "Unexpected HTTP status: " + responseStatus
                    );
                }
            }

            org.junit.jupiter.api.Assertions.assertEquals(1, created);
            org.junit.jupiter.api.Assertions.assertEquals(19, duplicate);
            org.junit.jupiter.api.Assertions.assertEquals(10, rateLimited);

        } finally {
            start.countDown();
            executor.shutdownNow();
            executor.awaitTermination(15, TimeUnit.SECONDS);
        }
    }

    @Test
    void shouldReturnSameGenericResponseForUnknownEmailAndWrongPassword()
            throws Exception {

        registerAccount(email);

        String unknownEmail =
                "missing-" + UUID.randomUUID() + "@example.com";

        String clientIp = "198.51.100." +
                (1 + Math.floorMod(UUID.randomUUID().hashCode(), 254));

        MvcResult existingAccount = mockMvc.perform(post("/api/auth/login")
                .with(request -> {
                    request.setRemoteAddr(clientIp);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content(createRequest(email, "WrongPassword123!")))
                .andExpect(status().isUnauthorized())
                .andReturn();

        MvcResult unknownAccount = mockMvc.perform(post("/api/auth/login")
                .with(request -> {
                    request.setRemoteAddr(clientIp);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content(createRequest(unknownEmail, "WrongPassword123!")))
                .andExpect(status().isUnauthorized())
                .andReturn();

        org.junit.jupiter.api.Assertions.assertEquals(
                existingAccount.getResponse().getContentAsString(),
                unknownAccount.getResponse().getContentAsString(),
                "Existing and nonexistent accounts must receive identical error responses."
        );
    }
}