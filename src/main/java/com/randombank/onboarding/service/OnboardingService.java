package com.randombank.onboarding.service;

import com.randombank.onboarding.config.BankProperties;
import com.randombank.onboarding.dto.*;
import com.randombank.onboarding.entity.BankAccount;
import com.randombank.onboarding.entity.Customer;
import com.randombank.onboarding.exception.CountryNotAllowedException;
import com.randombank.onboarding.exception.InvalidCredentialsException;
import com.randombank.onboarding.exception.UnderageCustomerException;
import com.randombank.onboarding.exception.UsernameAlreadyExistsException;
import com.randombank.onboarding.repository.BankAccountRepository;
import com.randombank.onboarding.repository.CustomerRepository;
import com.randombank.onboarding.security.TokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;

@Slf4j
@Service
@RequiredArgsConstructor
public class OnboardingService {

    private static final int MINIMUM_AGE_YEARS = 18;

    private final CustomerRepository customerRepository;
    private final BankAccountRepository bankAccountRepository;
    private final IbanGeneratorService ibanGeneratorService;
    private final PasswordGeneratorService passwordGeneratorService;
    private final TokenService tokenService;
    private final BankProperties bankProperties;

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        String normalizedUsername = request.getUsername().trim();
        String country = request.getAddress().getCountryCode().trim().toUpperCase();

        log.info("Processing registration request for username='{}', country='{}'", normalizedUsername, country);

        // 1. Country eligibility check
        boolean isCountryAllowed = bankProperties.getAllowedCountries().stream()
                .anyMatch(c -> c.equalsIgnoreCase(country));
        if (!isCountryAllowed) {
            log.warn("Registration rejected for username='{}': unsupported country '{}'", normalizedUsername, country);
            throw new CountryNotAllowedException(
                    "Registration is currently restricted to residents of: " + bankProperties.getAllowedCountries());
        }

        // 2. Age eligibility check (18+)
        int age = Period.between(request.getDateOfBirth(), LocalDate.now()).getYears();
        if (age < MINIMUM_AGE_YEARS) {
            log.warn("Registration rejected for username='{}': applicant is underage (age={})", normalizedUsername, age);
            throw new UnderageCustomerException("Customer must be at least 18 years old to register");
        }

        // 3. Unique username check
        if (customerRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            log.warn("Registration rejected: username '{}' is already taken", normalizedUsername);
            throw new UsernameAlreadyExistsException(
                    "Username '" + normalizedUsername + "' is already taken. Please choose another.");
        }

        // 4. Generate credentials and IBAN BEFORE saving (zero PENDING updates)
        String defaultPassword = passwordGeneratorService.generateDefaultPassword();
        Long nextSequence = bankAccountRepository.getNextAccountSequence();
        String generatedIban = ibanGeneratorService.generateDutchIban(nextSequence);

        Customer customer = Customer.builder()
                .fullName(request.getName().trim())
                .username(normalizedUsername)
                .password(defaultPassword)
                .dateOfBirth(request.getDateOfBirth())
                .streetAddress(request.getAddress().getStreet().trim())
                .city(request.getAddress().getCity().trim())
                .postalCode(request.getAddress().getPostalCode().trim().toUpperCase())
                .countryCode(country)
                .build();

        BankAccount account = BankAccount.builder()
                .iban(generatedIban)
                .accountType(bankProperties.getDefaultAccountType())
                .balance(bankProperties.getInitialBalance())
                .currency(bankProperties.getDefaultCurrency())
                .build();

        customer.attachAccount(account);
        customerRepository.save(customer); // Single cascade persist

        log.info("Customer '{}' successfully onboarded with IBAN '{}'", normalizedUsername, generatedIban);

        RegisterResponse response = new RegisterResponse();
        response.setMessage("Registration successful. Please use your generated password to log in.");
        response.setUsername(normalizedUsername);
        response.setDefaultPassword(defaultPassword);
        return response;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String normalizedUsername = request.getUsername().trim();
        log.info("Login attempt for username='{}'", normalizedUsername);

        Customer customer = customerRepository.findByUsernameIgnoreCase(normalizedUsername)
                .orElseThrow(() -> {
                    log.warn("Login failed: unknown username '{}'", normalizedUsername);
                    return new InvalidCredentialsException("Invalid username or password");
                });

        if (!customer.getPassword().equals(request.getPassword())) {
            log.warn("Login failed: invalid password for username '{}'", normalizedUsername);
            throw new InvalidCredentialsException("Invalid username or password");
        }

        String token = tokenService.issueToken(customer.getUsername());
        log.info("Login successful for username='{}'", customer.getUsername());

        LoginResponse response = new LoginResponse();
        response.setMessage("Login successful");
        response.setUsername(customer.getUsername());
        response.setAccessToken(token);
        return response;
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "accountOverview", key = "#username.toLowerCase()")
    public AccountOverviewResponse getAccountOverview(String username) {
        log.debug("Cache miss for account overview — querying database for username='{}'", username);

        BankAccount account = bankAccountRepository.findByCustomerUsernameIgnoreCase(username)
                .orElseThrow(() -> new InvalidCredentialsException("No bank account found for authenticated user"));

        AccountOverviewResponse response = new AccountOverviewResponse();
        response.setAccountNumber(account.getIban());
        response.setAccountType(account.getAccountType());
        response.setBalance(account.getBalance().setScale(2, java.math.RoundingMode.HALF_UP).doubleValue());
        response.setCurrency(account.getCurrency());
        return response;
    }
}