package com.ewallet.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Response DTO for account information.
 */
public class AccountResponse {

    private String accountNumber;
    private BigDecimal balance;
    private int partitionId;
    private Instant createdAt;
    private Instant lastModified;
    private long version;

    public AccountResponse() {}

    public AccountResponse(String accountNumber, BigDecimal balance, int partitionId,
                          Instant createdAt, Instant lastModified, long version) {
        this.accountNumber = accountNumber;
        this.balance = balance;
        this.partitionId = partitionId;
        this.createdAt = createdAt;
        this.lastModified = lastModified;
        this.version = version;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public int getPartitionId() {
        return partitionId;
    }

    public void setPartitionId(int partitionId) {
        this.partitionId = partitionId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getLastModified() {
        return lastModified;
    }

    public void setLastModified(Instant lastModified) {
        this.lastModified = lastModified;
    }

    public long getVersion() {
        return version;
    }

    public void setVersion(long version) {
        this.version = version;
    }
}
