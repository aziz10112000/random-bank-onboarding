package com.randombank.onboarding.dto;

public record LoginResponse(
        String message,
        String username,
        String accessToken
) {}