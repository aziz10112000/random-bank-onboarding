package com.randombank.onboarding.exception;

import com.randombank.onboarding.dto.ApiErrorResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.HttpRequestMethodNotSupportedException;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = new MockHttpServletRequest("POST", "/register");
    }

    @Test
    void handleDuplicateUsername_returns409() {
        ResponseEntity<ApiErrorResponse> res = handler.handleDuplicateUsername(
                new UsernameAlreadyExistsException("Taken"), request);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(res.getBody().getError()).isEqualTo("Username Unavailable");
    }

    @Test
    void handleDataIntegrityViolation_returns409() {
        ResponseEntity<ApiErrorResponse> res = handler.handleDataIntegrityViolation(
                new DataIntegrityViolationException("Unique index violation"), request);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(res.getBody().getError()).isEqualTo("Data Integrity Conflict");
    }

    @Test
    void handleCountryNotAllowed_returns403() {
        ResponseEntity<ApiErrorResponse> res = handler.handleCountryNotAllowed(
                new CountryNotAllowedException("Only NL/BE"), request);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void handleAuthFailure_returns401() {
        ResponseEntity<ApiErrorResponse> res = handler.handleAuthFailure(
                new InvalidCredentialsException("Bad token"), request);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void handleUnderage_returns400() {
        ResponseEntity<ApiErrorResponse> res = handler.handleUnderage(
                new UnderageCustomerException("Under 18"), request);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void handleMalformedJson_returns400() {
        ResponseEntity<ApiErrorResponse> res = handler.handleMalformedJson(
        new HttpMessageNotReadableException("Bad JSON",
                new MockHttpInputMessage("{}".getBytes(StandardCharsets.UTF_8))),
        request);
    }

    @Test
    void handleRateLimit_returns429() {
        ResponseEntity<ApiErrorResponse> res = handler.handleRateLimit(
                new RateLimitExceededException("Too fast"), request);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    void handleMethodNotAllowed_returns405() {
        ResponseEntity<ApiErrorResponse> res = handler.handleMethodNotAllowed(
                new HttpRequestMethodNotSupportedException("DELETE"), request);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
    }

    @Test
    void handleGenericException_returns500StandardWrapper() {
        ResponseEntity<ApiErrorResponse> res = handler.handleGenericException(
                new RuntimeException("Unexpected NPE"), request);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(res.getBody().getStatus()).isEqualTo(500);
        assertThat(res.getBody().getPath()).isEqualTo("/register");
    }
}