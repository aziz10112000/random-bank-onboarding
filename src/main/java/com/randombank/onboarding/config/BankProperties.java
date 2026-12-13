package com.randombank.onboarding.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.List;

@Data
@Configuration
@ConfigurationProperties(prefix = "randombank")
public class BankProperties {
    private String bankCode;
    private String defaultCurrency;
    private String defaultAccountType;
    private BigDecimal initialBalance;
    private List<String> allowedCountries;
    private RateLimit rateLimit = new RateLimit();

    @Data
    public static class RateLimit {
        private int maxRequestsPerSecond = 2;
    }
}