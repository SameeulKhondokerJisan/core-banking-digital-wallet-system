package com.bank.corebanking.exception;

/** A transfer that can never succeed, such as one to the same account (HTTP 400). */
public class InvalidTransferException extends RuntimeException {
    public InvalidTransferException(String message) {
        super(message);
    }
}
