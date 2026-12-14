package com.randombank.onboarding.controller;

import com.randombank.onboarding.api.OnboardingApi;
import com.randombank.onboarding.dto.*;
import com.randombank.onboarding.security.TokenService;
import com.randombank.onboarding.service.OnboardingService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Slf4j
@RestController
@RequiredArgsConstructor
public class CustomerController implements OnboardingApi {

    private final OnboardingService onboardingService;
    private final TokenService tokenService;

    @Override
    public ResponseEntity<RegisterResponse> registerCustomer(RegisterRequest registerRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(onboardingService.register(registerRequest));
    }

    @Override
    public ResponseEntity<LoginResponse> loginCustomer(LoginRequest loginRequest) {
        return ResponseEntity.ok(onboardingService.login(loginRequest));
    }

    @Override
    public ResponseEntity<AccountOverviewResponse> getAccountOverview() {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        String username = tokenService.resolveUsername(authHeader);
        return ResponseEntity.ok(onboardingService.getAccountOverview(username));
    }
}