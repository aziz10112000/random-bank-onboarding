package com.randombank.onboarding.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "randombank")
public class BankProperties {

    private String bankCode = "RNDB";
    private String defaultCurrency = "EUR";
    private String defaultAccountType = "CURRENT";
    private BigDecimal initialBalance = BigDecimal.ZERO;
    private List<String> allowedCountries = List.of("NL", "BE");
    private RateLimit rateLimit = new RateLimit();
    private Jwt jwt = new Jwt();

    @Getter
    @Setter
    public static class RateLimit {
        private int maxRequestsPerSecond = 2;
    }

    @Getter
    @Setter
    public static class Jwt {
        private String secret = "RandomBankSuperSecretSigningKeyForHmacSha256MustBeAtLeast32Bytes!";
        private long expirationSeconds = 900;
    }
}