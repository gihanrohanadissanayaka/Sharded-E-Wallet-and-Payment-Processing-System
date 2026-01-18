package com.ewallet.exception;

/**
 * Exception thrown when a transaction fails.
 */
public class TransactionException extends RuntimeException {

    private final String transactionId;

    public TransactionException(String transactionId, String message) {
        super(message);
        this.transactionId = transactionId;
    }

    public TransactionException(String transactionId, String message, Throwable cause) {
        super(message, cause);
        this.transactionId = transactionId;
    }

    public String getTransactionId() {
        return transactionId;
    }
}
