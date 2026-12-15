package com.randombank.onboarding.service;

import com.randombank.onboarding.config.BankProperties;
import com.randombank.onboarding.dto.*;
import com.randombank.onboarding.entity.BankAccount;
import com.randombank.onboarding.entity.Customer;
import com.randombank.onboarding.exception.*;
import com.randombank.onboarding.repository.BankAccountRepository;
import com.randombank.onboarding.repository.CustomerRepository;
import com.randombank.onboarding.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OnboardingServiceTest {

    @Mock private CustomerRepository customerRepository;
    @Mock private BankAccountRepository bankAccountRepository;
    @Mock private IbanGeneratorService ibanGeneratorService;
    @Mock private PasswordGeneratorService passwordGeneratorService;
    @Mock private JwtService jwtService;

    private OnboardingService onboardingService;

    @BeforeEach
    void setUp() {
        BankProperties props = new BankProperties();
        onboardingService = new OnboardingService(
                customerRepository, bankAccountRepository, ibanGeneratorService,
                passwordGeneratorService, jwtService, props);
    }

    @Test
    void register_validCustomer_persistsSingleCascadeAndReturnsPassword() {
        RegisterRequest req = buildRequest("jandevries", LocalDate.of(1995, 5, 10), "NL");
        when(customerRepository.existsByUsernameIgnoreCase("jandevries")).thenReturn(false);
        when(passwordGeneratorService.generateDefaultPassword()).thenReturn("SecretPass1!");
        when(bankAccountRepository.getNextAccountSequence()).thenReturn(1000000001L);
        when(ibanGeneratorService.generateDutchIban(1000000001L)).thenReturn("NL25RNDB1000000001");

        RegisterResponse res = onboardingService.register(req);

        assertThat(res.getUsername()).isEqualTo("jandevries");
        assertThat(res.getDefaultPassword()).isEqualTo("SecretPass1!");

        ArgumentCaptor<Customer> captor = ArgumentCaptor.forClass(Customer.class);
        verify(customerRepository, times(1)).save(captor.capture());
        assertThat(captor.getValue().getBankAccount().getIban()).isEqualTo("NL25RNDB1000000001");
    }

    @Test
    void register_disallowedCountry_throwsCountryNotAllowed() {
        RegisterRequest req = buildRequest("hans", LocalDate.of(1990, 1, 1), "DE");

        assertThatThrownBy(() -> onboardingService.register(req))
                .isInstanceOf(CountryNotAllowedException.class);
        verify(customerRepository, never()).save(any());
    }

    @Test
    void register_underage_throwsUnderageCustomer() {
        RegisterRequest req = buildRequest("kiduser", LocalDate.now().minusYears(17), "NL");

        assertThatThrownBy(() -> onboardingService.register(req))
                .isInstanceOf(UnderageCustomerException.class);
        verify(customerRepository, never()).save(any());
    }

    @Test
    void register_duplicateUsername_throwsUsernameAlreadyExists() {
        RegisterRequest req = buildRequest("jandevries", LocalDate.of(1990, 1, 1), "BE");
        when(customerRepository.existsByUsernameIgnoreCase("jandevries")).thenReturn(true);

        assertThatThrownBy(() -> onboardingService.register(req))
                .isInstanceOf(UsernameAlreadyExistsException.class);
        verify(customerRepository, never()).save(any());
    }

    @Test
    void login_validCredentials_returnsJwt() {
        Customer customer = Customer.builder().username("jandevries").password("Pass123!").build();
        when(customerRepository.findByUsernameIgnoreCase("jandevries")).thenReturn(Optional.of(customer));
        when(jwtService.generateToken("jandevries")).thenReturn("jwt.token.value");

        LoginRequest req = new LoginRequest();
        req.setUsername("jandevries");
        req.setPassword("Pass123!");

        LoginResponse res = onboardingService.login(req);
        assertThat(res.getAccessToken()).isEqualTo("jwt.token.value");
    }

    @Test
    void login_wrongPassword_throwsInvalidCredentials() {
        Customer customer = Customer.builder().username("jandevries").password("Pass123!").build();
        when(customerRepository.findByUsernameIgnoreCase("jandevries")).thenReturn(Optional.of(customer));

        LoginRequest req = new LoginRequest();
        req.setUsername("jandevries");
        req.setPassword("WrongPass!");

        assertThatThrownBy(() -> onboardingService.login(req))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void getAccountOverview_existingUser_returnsAccountDetails() {
        BankAccount account = BankAccount.builder()
                .iban("NL25RNDB1000000001")
                .accountType("CURRENT")
                .balance(BigDecimal.ZERO)
                .currency("EUR")
                .build();
        when(bankAccountRepository.findByCustomerUsernameIgnoreCase("jandevries")).thenReturn(Optional.of(account));

        AccountOverviewResponse overview = onboardingService.getAccountOverview("jandevries");

        assertThat(overview.getAccountNumber()).isEqualTo("NL25RNDB1000000001");
        assertThat(overview.getCurrency()).isEqualTo("EUR");
        assertThat(overview.getBalance()).isEqualTo(0.0);
    }

    private RegisterRequest buildRequest(String username, LocalDate dob, String country) {
        AddressDto addr = new AddressDto();
        addr.setStreet("Keizersgracht 1");
        addr.setCity("Amsterdam");
        addr.setPostalCode("1015 CW");
        addr.setCountryCode(country);

        RegisterRequest req = new RegisterRequest();
        req.setName("Jan de Vries");
        req.setUsername(username);
        req.setDateOfBirth(dob);
        req.setAddress(addr);
        return req;
    }
}