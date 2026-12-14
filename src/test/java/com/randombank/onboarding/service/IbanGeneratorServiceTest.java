package com.randombank.onboarding.service;

import com.randombank.onboarding.config.BankProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;

import static org.assertj.core.api.Assertions.assertThat;

class IbanGeneratorServiceTest {

    private IbanGeneratorService ibanGeneratorService;

    @BeforeEach
    void setUp() {
        BankProperties props = new BankProperties();
        props.setBankCode("RNDB");
        ibanGeneratorService = new IbanGeneratorService(props);
    }

    @Test
    void generateDutchIban_producesValid18CharMod97Iban() {
        String iban = ibanGeneratorService.generateDutchIban(1000000001L);

        assertThat(iban).hasSize(18);
        assertThat(iban).startsWith("NL");
        assertThat(iban.substring(4, 8)).isEqualTo("RNDB");
        assertThat(iban.substring(8)).isEqualTo("1000000001");
        assertThat(mod97Remainder(iban))
                .as("ISO 13616 MOD-97 remainder for %s must be 1", iban)
                .isEqualTo(1);
    }

    @Test
    void generateDutchIban_generatesDistinctIbansForDistinctSequences() {
        String iban1 = ibanGeneratorService.generateDutchIban(1000000001L);
        String iban2 = ibanGeneratorService.generateDutchIban(1000000002L);

        assertThat(iban1).isNotEqualTo(iban2);
        assertThat(mod97Remainder(iban2))
                .as("ISO 13616 MOD-97 remainder for %s must be 1", iban2)
                .isEqualTo(1);
    }

    private int mod97Remainder(String iban) {
        String rearranged = iban.substring(4) + iban.substring(0, 4);
        StringBuilder numeric = new StringBuilder();
        for (char c : rearranged.toCharArray()) {
            if (c >= 'A' && c <= 'Z') {
                numeric.append(c - 'A' + 10);
            } else {
                numeric.append(c);
            }
        }
        return new BigInteger(numeric.toString()).mod(BigInteger.valueOf(97)).intValue();
    }
}