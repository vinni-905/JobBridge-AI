package com.jobbridge.backend.service;

public class LoginRateLimitExceededException extends RuntimeException {

    public LoginRateLimitExceededException() {
        this("Too many failed login attempts. Please try again in 15 minutes.");
    }

    public LoginRateLimitExceededException(String message) {
        super(message);
    }
}