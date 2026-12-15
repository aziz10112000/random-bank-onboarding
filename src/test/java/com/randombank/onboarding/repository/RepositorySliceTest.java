package com.randombank.onboarding.repository;

import com.randombank.onboarding.entity.BankAccount;
import com.randombank.onboarding.entity.Customer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class RepositorySliceTest {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private BankAccountRepository bankAccountRepository;

    @Test
    void repositories_persistAndQueryCaseInsensitivelyAndIncrementSequence() {
        Long seq1 = bankAccountRepository.getNextAccountSequence();
        Long seq2 = bankAccountRepository.getNextAccountSequence();
        assertThat(seq2).isGreaterThan(seq1);

        Customer customer = Customer.builder()
                .fullName("Marie Peeters")
                .username("MariePeeters")
                .password("Secret123!")
                .dateOfBirth(LocalDate.of(1992, 3, 22))
                .streetAddress("Meir 45")
                .city("Antwerp")
                .postalCode("2000")
                .countryCode("BE")
                .build();

        BankAccount account = BankAccount.builder()
                .iban("NL41RNDB1000000009")
                .accountType("CURRENT")
                .balance(BigDecimal.ZERO)
                .currency("EUR")
                .build();

        customer.attachAccount(account);
        customerRepository.saveAndFlush(customer);

        assertThat(customerRepository.existsByUsernameIgnoreCase("mariepeeters")).isTrue();
        assertThat(customerRepository.findByUsernameIgnoreCase("MARIEPEETERS")).isPresent();
        assertThat(bankAccountRepository.findByCustomerUsernameIgnoreCase("mariepeeters"))
                .isPresent()
                .get()
                .extracting(BankAccount::getIban)
                .isEqualTo("NL41RNDB1000000009");
    }
}