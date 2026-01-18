package com.ewallet.exception;

/**
 * Exception thrown when there is insufficient balance for a transaction.
 */
public class InsufficientBalanceException extends RuntimeException {

    private final String accountNumber;

    public InsufficientBalanceException(String accountNumber) {
        super("Insufficient balance in account: " + accountNumber);
        this.accountNumber = accountNumber;
    }

    public String getAccountNumber() {
        return accountNumber;
    }
}
