package com.ewallet.service;

import com.ewallet.domain.Account;
import com.ewallet.partition.Partition;
import com.ewallet.partition.PartitionManager;
import com.ewallet.partition.PartitionNode;
import com.ewallet.replication.LeaderElection;
import com.ewallet.replication.ReplicationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Service for account management operations.
 * Handles account creation and retrieval.
 */
@Service
public class AccountService {

    private static final Logger logger = LoggerFactory.getLogger(AccountService.class);

    private final PartitionManager partitionManager;
    private final ReplicationService replicationService;
    private final LeaderElection leaderElection;

    public AccountService(PartitionManager partitionManager,
                         ReplicationService replicationService,
                         LeaderElection leaderElection) {
        this.partitionManager = partitionManager;
        this.replicationService = replicationService;
        this.leaderElection = leaderElection;
    }

    /**
     * Creates a new account (Clerk operation).
     * The account is assigned to a partition based on its account number.
     */
    public Account createAccount(String accountNumber, BigDecimal initialBalance) {
        logger.info("Creating account: {} with initial balance: {}", accountNumber, initialBalance);

        // Validate inputs
        if (accountNumber == null || accountNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("Account number cannot be null or empty");
        }

        if (initialBalance == null || initialBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Initial balance must be non-negative");
        }

        // Check if account already exists
        if (partitionManager.accountExists(accountNumber)) {
            throw new IllegalArgumentException("Account already exists: " + accountNumber);
        }

        // Resolve partition
        Partition partition = partitionManager.getPartitionForAccount(accountNumber);
        
        // Ensure we have a leader
        PartitionNode leader = leaderElection.getOrElectLeader(partition);
        if (leader == null) {
            throw new IllegalStateException("No leader available for partition " + partition.getPartitionId());
        }

        // Create account via leader
        Account account = partition.createAccount(accountNumber, initialBalance);

        // Replicate to followers
        replicationService.replicateToFollowers(partition);

        logger.info("Account {} created in partition {} by leader {}",
                accountNumber, partition.getPartitionId(), leader.getNodeId());

        return account;
    }

    /**
     * Gets an account by account number.
     */
    public Optional<Account> getAccount(String accountNumber) {
        return partitionManager.findAccount(accountNumber);
    }

    /**
     * Checks if an account exists.
     */
    public boolean accountExists(String accountNumber) {
        return partitionManager.accountExists(accountNumber);
    }

    /**
     * Gets the partition ID for an account.
     */
    public int getPartitionId(String accountNumber) {
        return partitionManager.resolvePartitionId(accountNumber);
    }

    /**
     * Gets all accounts across all partitions.
     */
    public List<Account> getAllAccounts() {
        List<Account> allAccounts = new ArrayList<>();
        for (Partition partition : partitionManager.getAllPartitions()) {
            allAccounts.addAll(partition.getAllAccounts());
        }
        return allAccounts;
    }

    /**
     * Gets all accounts in a specific partition.
     */
    public List<Account> getAccountsInPartition(int partitionId) {
        Partition partition = partitionManager.getPartition(partitionId);
        return new ArrayList<>(partition.getAllAccounts());
    }
}
