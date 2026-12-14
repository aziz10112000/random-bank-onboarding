package com.randombank.onboarding.exception;

public class UnderageCustomerException extends RuntimeException {

    public UnderageCustomerException(String message) {
        super(message);
    }
}