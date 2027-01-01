package com.jobbridge.backend.controller;

import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.jobbridge.backend.service.LoginRateLimitExceededException;

@RestControllerAdvice
public class LoginRateLimitExceptionHandler {

    @ExceptionHandler(LoginRateLimitExceededException.class)
    public ResponseEntity<Map<String, String>> handleRateLimit(
            LoginRateLimitExceededException exception) {

        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, "900")
                .body(Map.of("message", exception.getMessage()));
    }
}