package com.bank.corebanking.exception;

/** A withdrawal or transfer larger than the balance (HTTP 422). */
public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException(String accountNumber) {
        super("Account " + accountNumber + " has insufficient funds");
    }
}
