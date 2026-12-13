package com.randombank.onboarding.exception;

public class CountryNotAllowedException extends RuntimeException {

    public CountryNotAllowedException(String message) {
        super(message);
    }
}