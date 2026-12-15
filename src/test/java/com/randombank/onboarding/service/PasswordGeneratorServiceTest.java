package com.randombank.onboarding.service;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordGeneratorServiceTest {

    private final PasswordGeneratorService passwordGeneratorService = new PasswordGeneratorService();

    @Test
    void generateDefaultPassword_meetsLengthAndAlphanumericFormat() {
        String password = passwordGeneratorService.generateDefaultPassword();

        assertThat(password).hasSize(12);
        assertThat(password).matches("^[A-Za-z0-9]{12}$");
    }

    @Test
    void generateDefaultPassword_producesUniqueValues() {
        Set<String> generated = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            generated.add(passwordGeneratorService.generateDefaultPassword());
        }
        assertThat(generated).hasSize(50);
    }
}