package com.randombank.onboarding.controller;

import com.randombank.onboarding.api.OnboardingApi;
import com.randombank.onboarding.dto.*;
import com.randombank.onboarding.security.JwtAuthInterceptor;
import com.randombank.onboarding.service.OnboardingService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@RestController
@RequiredArgsConstructor
public class CustomerController implements OnboardingApi {

    private final OnboardingService onboardingService;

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
        String username = (String) request.getAttribute(JwtAuthInterceptor.AUTHENTICATED_USERNAME_ATTR);
        return ResponseEntity.ok(onboardingService.getAccountOverview(username));
    }
}