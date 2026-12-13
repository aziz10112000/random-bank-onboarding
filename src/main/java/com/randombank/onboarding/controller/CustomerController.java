package com.randombank.onboarding.controller;

import com.randombank.onboarding.dto.*;
import com.randombank.onboarding.security.TokenService;
import com.randombank.onboarding.service.OnboardingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequiredArgsConstructor
public class CustomerController {

    private final OnboardingService onboardingService;
    private final TokenService tokenService;

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(onboardingService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(onboardingService.login(request));
    }

    @GetMapping("/overview")
    public ResponseEntity<AccountOverviewResponse> overview(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        String username = tokenService.resolveUsername(authHeader);
        return ResponseEntity.ok(onboardingService.getAccountOverview(username));
    }
}