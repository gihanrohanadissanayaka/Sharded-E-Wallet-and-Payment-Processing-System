package com.ewallet.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Represents a user account in the e-wallet system.
 * Each account belongs to exactly one partition (shard).
 */
public class Account {

    private final String accountNumber;
    private final int partitionId;
    private BigDecimal balance;
    private final Instant createdAt;
    private Instant lastModified;
    private long version; // For optimistic locking
    private final ReentrantLock lock = new ReentrantLock();

    public Account(String accountNumber, int partitionId, BigDecimal initialBalance) {
        this.accountNumber = accountNumber;
        this.partitionId = partitionId;
        this.balance = initialBalance;
        this.createdAt = Instant.now();
        this.lastModified = Instant.now();
        this.version = 0;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public int getPartitionId() {
        return partitionId;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
        this.lastModified = Instant.now();
        this.version++;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastModified() {
        return lastModified;
    }

    public long getVersion() {
        return version;
    }

    public ReentrantLock getLock() {
        return lock;
    }

    /**
     * Credits amount to the account (thread-safe).
     */
    public void credit(BigDecimal amount) {
        lock.lock();
        try {
            this.balance = this.balance.add(amount);
            this.lastModified = Instant.now();
            this.version++;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Debits amount from the account (thread-safe).
     * Returns false if insufficient balance.
     */
    public boolean debit(BigDecimal amount) {
        lock.lock();
        try {
            if (this.balance.compareTo(amount) < 0) {
                return false;
            }
            this.balance = this.balance.subtract(amount);
            this.lastModified = Instant.now();
            this.version++;
            return true;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Account account = (Account) o;
        return Objects.equals(accountNumber, account.accountNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(accountNumber);
    }

    @Override
    public String toString() {
        return "Account{" +
                "accountNumber='" + accountNumber + '\'' +
                ", partitionId=" + partitionId +
                ", balance=" + balance +
                ", version=" + version +
                '}';
    }
}
