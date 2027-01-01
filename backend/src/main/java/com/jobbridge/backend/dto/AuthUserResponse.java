package com.jobbridge.backend.dto;

public record AuthUserResponse(
    Long id,
    String email,
    String role
) {}