package com.randombank.onboarding.service;

import com.randombank.onboarding.config.BankProperties;
import com.randombank.onboarding.dto.*;
import com.randombank.onboarding.entity.BankAccount;
import com.randombank.onboarding.entity.Customer;
import com.randombank.onboarding.exception.CountryNotAllowedException;
import com.randombank.onboarding.exception.InvalidCredentialsException;
import com.randombank.onboarding.exception.UsernameAlreadyExistsException;
import com.randombank.onboarding.repository.BankAccountRepository;
import com.randombank.onboarding.repository.CustomerRepository;
import com.randombank.onboarding.security.TokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OnboardingService {

    private final CustomerRepository customerRepository;
    private final BankAccountRepository bankAccountRepository;
    private final IbanGeneratorService ibanGeneratorService;
    private final PasswordGeneratorService passwordGeneratorService;
    private final TokenService tokenService;
    private final BankProperties bankProperties;

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        String country = request.address().countryCode().trim().toUpperCase();
        boolean isCountryAllowed = bankProperties.getAllowedCountries().stream()
                .anyMatch(c -> c.equalsIgnoreCase(country));

        if (!isCountryAllowed) {
            throw new CountryNotAllowedException(
                    "Registration is currently restricted to residents of: " + bankProperties.getAllowedCountries());
        }

        if (customerRepository.existsByUsernameIgnoreCase(request.username().trim())) {
            throw new UsernameAlreadyExistsException(
                    "Username '" + request.username() + "' is already taken. Please choose another.");
        }

        String defaultPassword = passwordGeneratorService.generateDefaultPassword();

        Customer customer = Customer.builder()
                .fullName(request.name().trim())
                .username(request.username().trim())
                .password(defaultPassword)
                .dateOfBirth(request.dateOfBirth())
                .streetAddress(request.address().street().trim())
                .city(request.address().city().trim())
                .postalCode(request.address().postalCode().trim())
                .countryCode(country)
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        BankAccount account = BankAccount.builder()
                .customer(savedCustomer)
                .iban("PENDING")
                .accountType(bankProperties.getDefaultAccountType())
                .balance(bankProperties.getInitialBalance())
                .currency(bankProperties.getDefaultCurrency())
                .build();

        BankAccount savedAccount = bankAccountRepository.save(account);
        savedAccount.setIban(ibanGeneratorService.generateDutchIban(savedAccount.getAccountSequence()));
        bankAccountRepository.save(savedAccount);

        return new RegisterResponse(
                "Registration successful. Please use your generated password to log in.",
                savedCustomer.getUsername(),
                defaultPassword
        );
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Customer customer = customerRepository.findByUsernameIgnoreCase(request.username().trim())
                .orElseThrow(() -> new InvalidCredentialsException("Invalid username or password"));

        if (!customer.getPassword().equals(request.password())) {
            throw new InvalidCredentialsException("Invalid username or password");
        }

        String token = tokenService.issueToken(customer.getUsername());
        return new LoginResponse("Login successful", customer.getUsername(), token);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "accountOverview", key = "#username.toLowerCase()")
    public AccountOverviewResponse getAccountOverview(String username) {
        BankAccount account = bankAccountRepository.findByCustomerUsernameIgnoreCase(username)
                .orElseThrow(() -> new InvalidCredentialsException("No bank account found for user"));

        return new AccountOverviewResponse(
                account.getIban(),
                account.getAccountType(),
                account.getBalance(),
                account.getCurrency()
        );
    }
}