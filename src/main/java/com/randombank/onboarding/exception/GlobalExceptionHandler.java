package com.randombank.onboarding.exception;

import com.randombank.onboarding.dto.ApiErrorResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .toList();
        return build(HttpStatus.BAD_REQUEST, "Validation Failed", "Invalid input fields", details);
    }

    @ExceptionHandler({UsernameAlreadyExistsException.class, DataIntegrityViolationException.class})
    public ResponseEntity<ApiErrorResponse> handleDuplicateUsername(RuntimeException ex) {
        return build(HttpStatus.CONFLICT, "Username Unavailable", ex.getMessage(), List.of());
    }

    @ExceptionHandler(CountryNotAllowedException.class)
    public ResponseEntity<ApiErrorResponse> handleCountryNotAllowed(CountryNotAllowedException ex) {
        return build(HttpStatus.FORBIDDEN, "Country Not Supported", ex.getMessage(), List.of());
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiErrorResponse> handleAuthFailure(InvalidCredentialsException ex) {
        return build(HttpStatus.UNAUTHORIZED, "Authentication Failed", ex.getMessage(), List.of());
    }

    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleRateLimit(RateLimitExceededException ex) {
        return build(HttpStatus.TOO_MANY_REQUESTS, "Rate Limit Exceeded", ex.getMessage(), List.of());
    }

    private ResponseEntity<ApiErrorResponse> build(HttpStatus status, String error, String message, List<String> details) {
        return ResponseEntity.status(status)
                .body(new ApiErrorResponse(Instant.now(), status.value(), error, message, details));
    }
}