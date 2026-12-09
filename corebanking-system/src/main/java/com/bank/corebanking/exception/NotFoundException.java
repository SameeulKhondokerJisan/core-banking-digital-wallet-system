package com.bank.corebanking.exception;

/** A customer, account or wallet that does not exist (HTTP 404). */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
