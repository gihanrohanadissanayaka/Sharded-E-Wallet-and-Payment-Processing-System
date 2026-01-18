package com.ewallet.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Represents a financial transaction in the system.
 */
public class Transaction {

    private final String transactionId;
    private final String sourceAccountNumber;
    private final String destinationAccountNumber;
    private final BigDecimal amount;
    private final TransactionType type;
    private TransactionStatus status;
    private final Instant createdAt;
    private Instant completedAt;
    private String failureReason;

    public Transaction(String sourceAccountNumber, String destinationAccountNumber, 
                       BigDecimal amount, TransactionType type) {
        this.transactionId = UUID.randomUUID().toString();
        this.sourceAccountNumber = sourceAccountNumber;
        this.destinationAccountNumber = destinationAccountNumber;
        this.amount = amount;
        this.type = type;
        this.status = TransactionStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getSourceAccountNumber() {
        return sourceAccountNumber;
    }

    public String getDestinationAccountNumber() {
        return destinationAccountNumber;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public TransactionType getType() {
        return type;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public void setStatus(TransactionStatus status) {
        this.status = status;
        if (status == TransactionStatus.COMPLETED || status == TransactionStatus.FAILED) {
            this.completedAt = Instant.now();
        }
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }

    public boolean isWithinPartition() {
        return type == TransactionType.WITHIN_PARTITION;
    }

    public boolean isCrossPartition() {
        return type == TransactionType.CROSS_PARTITION;
    }

    @Override
    public String toString() {
        return "Transaction{" +
                "transactionId='" + transactionId + '\'' +
                ", source='" + sourceAccountNumber + '\'' +
                ", destination='" + destinationAccountNumber + '\'' +
                ", amount=" + amount +
                ", type=" + type +
                ", status=" + status +
                '}';
    }
}
