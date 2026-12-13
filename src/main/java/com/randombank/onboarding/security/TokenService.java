package com.randombank.onboarding.security;

import com.randombank.onboarding.exception.InvalidCredentialsException;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TokenService {

    private final Map<String, String> activeTokens = new ConcurrentHashMap<>();

    public String issueToken(String username) {
        String token = UUID.randomUUID().toString();
        activeTokens.put(token, username.toLowerCase());
        return token;
    }

    public String resolveUsername(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new InvalidCredentialsException("Missing or invalid Authorization header. Expected: Bearer <token>");
        }
        String token = authorizationHeader.substring(7).trim();
        String username = activeTokens.get(token);
        if (username == null) {
            throw new InvalidCredentialsException("Invalid or expired session token. Please log in again.");
        }
        return username;
    }
}