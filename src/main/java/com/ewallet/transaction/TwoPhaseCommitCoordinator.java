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
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Implements Two-Phase Commit (2PC) for cross-partition transactions.
 * Ensures atomicity when transferring funds between accounts in different partitions.
 */
@Service
public class TwoPhaseCommitCoordinator {

    private static final Logger logger = LoggerFactory.getLogger(TwoPhaseCommitCoordinator.class);

    private final PartitionManager partitionManager;
    private final ReplicationService replicationService;
    
    // Tracks prepared transactions pending commit
    private final Map<String, PreparedTransaction> preparedTransactions = new ConcurrentHashMap<>();

    public TwoPhaseCommitCoordinator(PartitionManager partitionManager, 
                                     ReplicationService replicationService) {
        this.partitionManager = partitionManager;
        this.replicationService = replicationService;
    }

    /**
     * Executes a cross-partition transfer using 2PC.
     */
    public Transaction executeCrossPartitionTransfer(String sourceAccountNumber,
                                                      String destinationAccountNumber,
                                                      BigDecimal amount) {
        Transaction transaction = new Transaction(
                sourceAccountNumber, 
                destinationAccountNumber, 
                amount, 
                TransactionType.CROSS_PARTITION
        );

        logger.info("Starting 2PC for transaction {}: {} -> {}, amount: {}",
                transaction.getTransactionId(), sourceAccountNumber, destinationAccountNumber, amount);

        try {
            // Phase 1: Prepare
            transaction.setStatus(TransactionStatus.PREPARING);
            boolean prepareSuccess = preparePhase(transaction);

            if (!prepareSuccess) {
                logger.warn("2PC prepare phase failed for transaction {}", transaction.getTransactionId());
                abort(transaction);
                return transaction;
            }

            transaction.setStatus(TransactionStatus.PREPARED);
            logger.info("2PC prepare phase successful for transaction {}", transaction.getTransactionId());

            // Phase 2: Commit
            transaction.setStatus(TransactionStatus.COMMITTING);
            boolean commitSuccess = commitPhase(transaction);

            if (!commitSuccess) {
                logger.error("2PC commit phase failed for transaction {}", transaction.getTransactionId());
                abort(transaction);
                return transaction;
            }

            transaction.setStatus(TransactionStatus.COMPLETED);
            logger.info("2PC completed successfully for transaction {}", transaction.getTransactionId());

        } catch (Exception e) {
            logger.error("2PC failed for transaction {}: {}", 
                    transaction.getTransactionId(), e.getMessage());
            abort(transaction);
        }

        return transaction;
    }

    /**
     * Phase 1: Prepare
     * - Validates source has sufficient funds
     * - Reserves funds in source partition
     * - Validates destination account exists
     */
    private boolean preparePhase(Transaction transaction) {
        String sourceAccount = transaction.getSourceAccountNumber();
        String destAccount = transaction.getDestinationAccountNumber();
        BigDecimal amount = transaction.getAmount();

        // Get partitions
        Partition sourcePartition = partitionManager.getPartitionForAccount(sourceAccount);
        Partition destPartition = partitionManager.getPartitionForAccount(destAccount);

        // Validate source account and check balance
        Optional<Account> sourceOpt = sourcePartition.getAccount(sourceAccount);
        if (sourceOpt.isEmpty()) {
            transaction.setFailureReason("Source account not found: " + sourceAccount);
            return false;
        }

        Account source = sourceOpt.get();
        if (source.getBalance().compareTo(amount) < 0) {
            transaction.setFailureReason("Insufficient balance in source account");
            return false;
        }

        // Validate destination account exists
        Optional<Account> destOpt = destPartition.getAccount(destAccount);
        if (destOpt.isEmpty()) {
            transaction.setFailureReason("Destination account not found: " + destAccount);
            return false;
        }

        // Reserve funds (debit from source)
        source.getLock().lock();
        try {
            if (!source.debit(amount)) {
                transaction.setFailureReason("Failed to reserve funds");
                return false;
            }

            // Store prepared state
            preparedTransactions.put(transaction.getTransactionId(), 
                    new PreparedTransaction(transaction, sourcePartition, destPartition, source, destOpt.get()));

            logger.debug("Funds reserved for transaction {}: {} from account {}",
                    transaction.getTransactionId(), amount, sourceAccount);
            
            return true;
        } finally {
            source.getLock().unlock();
        }
    }

    /**
     * Phase 2: Commit
     * - Credits destination account
     * - Finalizes the transaction
     * - Replicates changes
     */
    private boolean commitPhase(Transaction transaction) {
        PreparedTransaction prepared = preparedTransactions.get(transaction.getTransactionId());
        
        if (prepared == null) {
            transaction.setFailureReason("Prepared transaction not found");
            return false;
        }

        Account destination = prepared.destinationAccount;
        BigDecimal amount = transaction.getAmount();

        destination.getLock().lock();
        try {
            // Credit destination
            destination.credit(amount);
            
            logger.debug("Funds credited for transaction {}: {} to account {}",
                    transaction.getTransactionId(), amount, destination.getAccountNumber());

            // Replicate changes to followers
            replicationService.replicateToFollowers(prepared.sourcePartition);
            replicationService.replicateToFollowers(prepared.destinationPartition);

            // Cleanup
            preparedTransactions.remove(transaction.getTransactionId());
            
            return true;
        } finally {
            destination.getLock().unlock();
        }
    }

    /**
     * Abort: Rollback the transaction
     */
    private void abort(Transaction transaction) {
        transaction.setStatus(TransactionStatus.ABORTING);
        
        PreparedTransaction prepared = preparedTransactions.get(transaction.getTransactionId());
        
        if (prepared != null) {
            // Rollback: credit back to source
            Account source = prepared.sourceAccount;
            source.getLock().lock();
            try {
                source.credit(transaction.getAmount());
                logger.info("Rolled back transaction {}: {} credited back to {}",
                        transaction.getTransactionId(), transaction.getAmount(), source.getAccountNumber());
            } finally {
                source.getLock().unlock();
            }

            // Replicate rollback
            replicationService.replicateToFollowers(prepared.sourcePartition);
            
            preparedTransactions.remove(transaction.getTransactionId());
        }

        transaction.setStatus(TransactionStatus.ROLLED_BACK);
    }

    /**
     * Internal class to track prepared transaction state.
     */
    private static class PreparedTransaction {
        final Transaction transaction;
        final Partition sourcePartition;
        final Partition destinationPartition;
        final Account sourceAccount;
        final Account destinationAccount;

        PreparedTransaction(Transaction transaction, Partition sourcePartition, 
                           Partition destinationPartition, Account sourceAccount, 
                           Account destinationAccount) {
            this.transaction = transaction;
            this.sourcePartition = sourcePartition;
            this.destinationPartition = destinationPartition;
            this.sourceAccount = sourceAccount;
            this.destinationAccount = destinationAccount;
        }
    }
}
