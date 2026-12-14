package com.randombank.onboarding.service;

import com.randombank.onboarding.config.BankProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigInteger;

@Service
@RequiredArgsConstructor
public class IbanGeneratorService {

    private final BankProperties bankProperties;

    public String generateDutchIban(long accountSequence) {
        String bankCode = bankProperties.getBankCode().toUpperCase();
        String tenDigitAccount = String.format("%010d", accountSequence % 10_000_000_000L);

        // ISO 13616: Move country code + dummy '00' check digits to the end
        String rearranged = bankCode + tenDigitAccount + "NL00";

        // Convert letters A-Z to 10-35; keep digits 0-9 as-is
        StringBuilder numericRepresentation = new StringBuilder();
        for (char ch : rearranged.toCharArray()) {
            if (ch >= 'A' && ch <= 'Z') {
                numericRepresentation.append(ch - 'A' + 10);
            } else {
                numericRepresentation.append(ch);
            }
        }

        BigInteger ibanNumber = new BigInteger(numericRepresentation.toString());
        int remainder = ibanNumber.mod(BigInteger.valueOf(97)).intValue();
        int checkDigits = 98 - remainder;

        return String.format("NL%02d%s%s", checkDigits, bankCode, tenDigitAccount);
    }
}