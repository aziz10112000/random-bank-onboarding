package com.randombank.onboarding.controller;

import com.randombank.onboarding.dto.*;
import com.randombank.onboarding.security.JwtAuthInterceptor;
import com.randombank.onboarding.service.OnboardingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerControllerTest {

    @Mock
    private OnboardingService onboardingService;

    @InjectMocks
    private CustomerController controller;

    @AfterEach
    void clearContext() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void registerCustomer_returns201Created() {
        RegisterRequest req = new RegisterRequest();
        RegisterResponse expected = new RegisterResponse();
        expected.setUsername("jandevries");
        when(onboardingService.register(req)).thenReturn(expected);

        ResponseEntity<RegisterResponse> response = controller.registerCustomer(req);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().getUsername()).isEqualTo("jandevries");
    }

    @Test
    void loginCustomer_returns200Ok() {
        LoginRequest req = new LoginRequest();
        LoginResponse expected = new LoginResponse();
        expected.setAccessToken("jwt-token");
        when(onboardingService.login(req)).thenReturn(expected);

        ResponseEntity<LoginResponse> response = controller.loginCustomer(req);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getAccessToken()).isEqualTo("jwt-token");
    }

    @Test
    void getAccountOverview_readsUsernameFromInterceptorAttribute() {
        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        servletRequest.setAttribute(JwtAuthInterceptor.AUTHENTICATED_USERNAME_ATTR, "jandevries");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(servletRequest));

        AccountOverviewResponse expected = new AccountOverviewResponse();
        expected.setAccountNumber("NL25RNDB1000000001");
        when(onboardingService.getAccountOverview("jandevries")).thenReturn(expected);

        ResponseEntity<AccountOverviewResponse> response = controller.getAccountOverview();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getAccountNumber()).isEqualTo("NL25RNDB1000000001");
    }
}