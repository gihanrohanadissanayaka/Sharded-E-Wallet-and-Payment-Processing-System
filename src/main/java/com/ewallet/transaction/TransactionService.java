package com.ewallet.transaction;

import com.ewallet.domain.Account;
import com.ewallet.domain.Transaction;
import com.ewallet.domain.TransactionStatus;
import com.ewallet.domain.TransactionType;
import com.ewallet.partition.Partition;
import com.ewallet.partition.PartitionManager;
import com.ewallet.replication.ReplicationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Handles all transaction processing in the e-wallet system.
 * Provides atomicity, consistency, and FIFO ordering for transactions.
 */
@Service
public class TransactionService {

    private static final Logger logger = LoggerFactory.getLogger(TransactionService.class);

    private final PartitionManager partitionManager;
    private final ReplicationService replicationService;
    private final TwoPhaseCommitCoordinator twoPhaseCommitCoordinator;
    
    // Transaction queues per partition
    private final Map<Integer, TransactionQueue> transactionQueues = new ConcurrentHashMap<>();
    
    // Lock for within-partition transactions
    private final Map<Integer, ReentrantLock> partitionLocks = new ConcurrentHashMap<>();
    
    // Transaction history
    private final List<Transaction> transactionHistory = new ArrayList<>();

    public TransactionService(PartitionManager partitionManager,
                              ReplicationService replicationService,
                              TwoPhaseCommitCoordinator twoPhaseCommitCoordinator) {
        this.partitionManager = partitionManager;
        this.replicationService = replicationService;
        this.twoPhaseCommitCoordinator = twoPhaseCommitCoordinator;
    }

    /**
     * Processes a fund transfer between two accounts.
     * Automatically determines if it's within-partition or cross-partition.
     */
    public Transaction transfer(String sourceAccountNumber, 
                                String destinationAccountNumber, 
                                BigDecimal amount) {
        // Validate inputs
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Transfer amount must be positive");
        }

        if (sourceAccountNumber.equals(destinationAccountNumber)) {
            throw new IllegalArgumentException("Source and destination accounts must be different");
        }

        // Determine transaction type
        boolean samePartition = partitionManager.isSamePartition(sourceAccountNumber, destinationAccountNumber);

        if (samePartition) {
            return executeWithinPartitionTransfer(sourceAccountNumber, destinationAccountNumber, amount);
        } else {
            return twoPhaseCommitCoordinator.executeCrossPartitionTransfer(
                    sourceAccountNumber, destinationAccountNumber, amount);
        }
    }

    /**
     * Executes a transfer within the same partition.
     * Uses locks to ensure atomicity and consistency.
     */
    private Transaction executeWithinPartitionTransfer(String sourceAccountNumber,
                                                        String destinationAccountNumber,
                                                        BigDecimal amount) {
        Transaction transaction = new Transaction(
                sourceAccountNumber,
                destinationAccountNumber,
                amount,
                TransactionType.WITHIN_PARTITION
        );

        int partitionId = partitionManager.resolvePartitionId(sourceAccountNumber);
        Partition partition = partitionManager.getPartition(partitionId);

        // Get or create partition lock
        ReentrantLock partitionLock = partitionLocks.computeIfAbsent(partitionId, 
                k -> new ReentrantLock(true)); // Fair lock for FIFO

        partitionLock.lock();
        try {
            logger.debug("Processing within-partition transfer: {} -> {}, amount: {}",
                    sourceAccountNumber, destinationAccountNumber, amount);

            // Get accounts
            Optional<Account> sourceOpt = partition.getAccount(sourceAccountNumber);
            Optional<Account> destOpt = partition.getAccount(destinationAccountNumber);

            if (sourceOpt.isEmpty()) {
                transaction.setStatus(TransactionStatus.FAILED);
                transaction.setFailureReason("Source account not found: " + sourceAccountNumber);
                return transaction;
            }

            if (destOpt.isEmpty()) {
                transaction.setStatus(TransactionStatus.FAILED);
                transaction.setFailureReason("Destination account not found: " + destinationAccountNumber);
                return transaction;
            }

            Account source = sourceOpt.get();
            Account destination = destOpt.get();

            // Lock accounts in consistent order to prevent deadlocks
            Account firstLock = source.getAccountNumber().compareTo(destination.getAccountNumber()) < 0 
                    ? source : destination;
            Account secondLock = firstLock == source ? destination : source;

            firstLock.getLock().lock();
            try {
                secondLock.getLock().lock();
                try {
                    // Check balance
                    if (source.getBalance().compareTo(amount) < 0) {
                        transaction.setStatus(TransactionStatus.FAILED);
                        transaction.setFailureReason("Insufficient balance");
                        return transaction;
                    }

                    // Execute transfer atomically
                    source.setBalance(source.getBalance().subtract(amount));
                    destination.setBalance(destination.getBalance().add(amount));

                    transaction.setStatus(TransactionStatus.COMPLETED);
                    logger.info("Within-partition transfer completed: {} from {} to {}",
                            amount, sourceAccountNumber, destinationAccountNumber);

                    // Replicate changes
                    replicationService.replicateToFollowers(partition);

                } finally {
                    secondLock.getLock().unlock();
                }
            } finally {
                firstLock.getLock().unlock();
            }

        } finally {
            partitionLock.unlock();
        }

        transactionHistory.add(transaction);
        return transaction;
    }

    /**
     * Gets the transaction history.
     */
    public List<Transaction> getTransactionHistory() {
        return new ArrayList<>(transactionHistory);
    }

    /**
     * Gets transactions for a specific account.
     */
    public List<Transaction> getTransactionsForAccount(String accountNumber) {
        List<Transaction> accountTransactions = new ArrayList<>();
        for (Transaction tx : transactionHistory) {
            if (tx.getSourceAccountNumber().equals(accountNumber) ||
                    tx.getDestinationAccountNumber().equals(accountNumber)) {
                accountTransactions.add(tx);
            }
        }
        return accountTransactions;
    }
}
