package com.ewallet.service;

import com.ewallet.domain.Account;
import com.ewallet.partition.Partition;
import com.ewallet.partition.PartitionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Service for balance inquiry operations.
 * Provides read-your-writes consistency for balance queries.
 */
@Service
public class BalanceService {

    private static final Logger logger = LoggerFactory.getLogger(BalanceService.class);

    private final PartitionManager partitionManager;

    public BalanceService(PartitionManager partitionManager) {
        this.partitionManager = partitionManager;
    }

    /**
     * Gets the balance of an account.
     * Reads from the leader to ensure read-your-writes consistency.
     */
    public BigDecimal getBalance(String accountNumber) {
        logger.debug("Querying balance for account: {}", accountNumber);

        Optional<Account> accountOpt = partitionManager.findAccount(accountNumber);
        
        if (accountOpt.isEmpty()) {
            throw new IllegalArgumentException("Account not found: " + accountNumber);
        }

        Account account = accountOpt.get();
        BigDecimal balance = account.getBalance();

        logger.debug("Balance for account {}: {}", accountNumber, balance);
        return balance;
    }

    /**
     * Checks if an account has sufficient balance.
     */
    public boolean hasSufficientBalance(String accountNumber, BigDecimal amount) {
        BigDecimal balance = getBalance(accountNumber);
        return balance.compareTo(amount) >= 0;
    }

    /**
     * Gets detailed account information including partition.
     */
    public AccountBalanceInfo getBalanceInfo(String accountNumber) {
        Optional<Account> accountOpt = partitionManager.findAccount(accountNumber);
        
        if (accountOpt.isEmpty()) {
            throw new IllegalArgumentException("Account not found: " + accountNumber);
        }

        Account account = accountOpt.get();
        Partition partition = partitionManager.getPartition(account.getPartitionId());

        return new AccountBalanceInfo(
                account.getAccountNumber(),
                account.getBalance(),
                account.getPartitionId(),
                partition.getLeader() != null ? partition.getLeader().getNodeId() : null,
                account.getLastModified(),
                account.getVersion()
        );
    }

    /**
     * DTO for account balance information.
     */
    public static class AccountBalanceInfo {
        private final String accountNumber;
        private final BigDecimal balance;
        private final int partitionId;
        private final String leaderNodeId;
        private final java.time.Instant lastModified;
        private final long version;

        public AccountBalanceInfo(String accountNumber, BigDecimal balance, int partitionId,
                                  String leaderNodeId, java.time.Instant lastModified, long version) {
            this.accountNumber = accountNumber;
            this.balance = balance;
            this.partitionId = partitionId;
            this.leaderNodeId = leaderNodeId;
            this.lastModified = lastModified;
            this.version = version;
        }

        public String getAccountNumber() { return accountNumber; }
        public BigDecimal getBalance() { return balance; }
        public int getPartitionId() { return partitionId; }
        public String getLeaderNodeId() { return leaderNodeId; }
        public java.time.Instant getLastModified() { return lastModified; }
        public long getVersion() { return version; }
    }
}
