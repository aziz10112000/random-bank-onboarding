package com.randombank.onboarding.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.randombank.onboarding.config.BankProperties;
import com.randombank.onboarding.exception.InvalidCredentialsException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

@Slf4j
@Service
public class JwtService {

    private static final String HMAC_ALGO = "HmacSHA256";
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();

    private final byte[] secretKeyBytes;
    private final long expirationSeconds;
    private final ObjectMapper objectMapper;

    public JwtService(BankProperties bankProperties, ObjectMapper objectMapper) {
        this.secretKeyBytes = bankProperties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8);
        this.expirationSeconds = bankProperties.getJwt().getExpirationSeconds();
        this.objectMapper = objectMapper;
    }

    public String generateToken(String username) {
        try {
            long nowEpoch = Instant.now().getEpochSecond();
            long expEpoch = nowEpoch + expirationSeconds;

            String headerJson = objectMapper.writeValueAsString(Map.of("alg", "HS256", "typ", "JWT"));
            String payloadJson = objectMapper.writeValueAsString(Map.of(
                    "sub", username.toLowerCase(),
                    "iat", nowEpoch,
                    "exp", expEpoch
            ));

            String encodedHeader = URL_ENCODER.encodeToString(headerJson.getBytes(StandardCharsets.UTF_8));
            String encodedPayload = URL_ENCODER.encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));
            String signingInput = encodedHeader + "." + encodedPayload;
            String encodedSignature = URL_ENCODER.encodeToString(sign(signingInput));

            return signingInput + "." + encodedSignature;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate JWT", ex);
        }
    }

    public String validateAndExtractUsername(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new InvalidCredentialsException("Missing or invalid Authorization header. Expected: Bearer <token>");
        }

        String token = authorizationHeader.substring(7).trim();
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new InvalidCredentialsException("Malformed JWT token");
        }

        try {
            String signingInput = parts[0] + "." + parts[1];
            byte[] expectedSig = sign(signingInput);
            byte[] actualSig = URL_DECODER.decode(parts[2]);

            if (!MessageDigest.isEqual(expectedSig, actualSig)) {
                log.warn("JWT signature verification failed");
                throw new InvalidCredentialsException("Invalid or tampered session token");
            }

            byte[] payloadBytes = URL_DECODER.decode(parts[1]);
            Map<String, Object> claims = objectMapper.readValue(payloadBytes, new TypeReference<>() {});

            Object expObj = claims.get("exp");
            Object subObj = claims.get("sub");
            if (expObj == null || subObj == null) {
                throw new InvalidCredentialsException("Invalid JWT claims");
            }

            long expEpoch = ((Number) expObj).longValue();
            if (Instant.now().getEpochSecond() >= expEpoch) {
                log.warn("Expired JWT rejected for subject='{}'", subObj);
                throw new InvalidCredentialsException("Session token has expired. Please log in again.");
            }

            return subObj.toString();
        } catch (InvalidCredentialsException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("JWT parsing error: {}", ex.getMessage());
            throw new InvalidCredentialsException("Invalid or malformed session token");
        }
    }

    private byte[] sign(String data) throws Exception {
        Mac mac = Mac.getInstance(HMAC_ALGO);
        mac.init(new SecretKeySpec(secretKeyBytes, HMAC_ALGO));
        return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
    }
}