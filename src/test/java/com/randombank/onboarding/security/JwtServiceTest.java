package com.randombank.onboarding.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.randombank.onboarding.config.BankProperties;
import com.randombank.onboarding.exception.InvalidCredentialsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private BankProperties properties;

    @BeforeEach
    void setUp() {
        properties = new BankProperties();
        properties.getJwt().setSecret("TestSecretKeyForRandomBankJwtSigningAtLeast32Chars!");
        properties.getJwt().setExpirationSeconds(600);
        jwtService = new JwtService(properties, new ObjectMapper());
    }

    @Test
    void generateAndValidate_validToken_returnsNormalizedUsername() {
        String token = jwtService.generateToken("JanDeVries");

        String subject = jwtService.validateAndExtractUsername("Bearer " + token);
        assertThat(subject).isEqualTo("jandevries");
    }

    @Test
    void validate_expiredToken_throwsInvalidCredentials() {
        properties.getJwt().setExpirationSeconds(-5);
        JwtService shortLivedJwtService = new JwtService(properties, new ObjectMapper());
        String expiredToken = shortLivedJwtService.generateToken("jandevries");

        assertThatThrownBy(() -> jwtService.validateAndExtractUsername("Bearer " + expiredToken))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessageContaining("expired");
    }

    @Test
    void validate_tamperedPayload_throwsInvalidCredentials() {
        String token = jwtService.generateToken("jandevries");
        String[] parts = token.split("\\.");
        String tampered = parts[0] + ".eyJzdWIiOiJhZG1pbiIsImV4cCI6OTk5OTk5OTk5OX0." + parts[2];

        assertThatThrownBy(() -> jwtService.validateAndExtractUsername("Bearer " + tampered))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void validate_missingOrNonBearerHeader_throwsInvalidCredentials() {
        assertThatThrownBy(() -> jwtService.validateAndExtractUsername(null))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThatThrownBy(() -> jwtService.validateAndExtractUsername("Basic abc123"))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}