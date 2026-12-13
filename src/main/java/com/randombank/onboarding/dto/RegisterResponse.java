package com.randombank.onboarding.dto;

public record RegisterResponse(
        String message,
        String username,
        String defaultPassword
) {}