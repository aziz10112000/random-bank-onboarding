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
        String bankCode = bankProperties.getBankCode().toUpperCase(); // e.g., RNDB
        String tenDigitAccount = String.format("%010d", accountSequence % 10_000_000_000L);

        // Step 1: Move country code + dummy '00' check digits to the end
        String rearranged = bankCode + tenDigitAccount + "NL00";

        // Step 2: Convert letters to numbers (A=10 ... Z=35)
        StringBuilder numericRepresentation = new StringBuilder();
        for (char ch : rearranged.toCharArray()) {
            if (Character.isLetter(ch)) {
                numericRepresentation.append(Character.getNumericValue(ch));
            } else {
                numericRepresentation.append(ch);
            }
        }

        // Step 3: Calculate MOD-97 check digits
        BigInteger ibanNumber = new BigInteger(numericRepresentation.toString());
        int remainder = ibanNumber.mod(BigInteger.valueOf(97)).intValue();
        int checkDigits = 98 - remainder;

        return String.format("NL%02d%s%s", checkDigits, bankCode, tenDigitAccount);
    }
}