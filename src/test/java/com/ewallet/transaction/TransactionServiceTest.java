package com.ewallet.transaction;

import com.ewallet.config.PartitionConfig;
import com.ewallet.domain.Account;
import com.ewallet.domain.Transaction;
import com.ewallet.domain.TransactionStatus;
import com.ewallet.partition.PartitionManager;
import com.ewallet.replication.LeaderElection;
import com.ewallet.replication.ReplicationService;
import com.ewallet.service.AccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for TransactionService - within and cross-partition transfers.
 */
class TransactionServiceTest {

    private PartitionManager partitionManager;
    private TransactionService transactionService;
    private AccountService accountService;

    @BeforeEach
    void setUp() {
        PartitionConfig config = new PartitionConfig();
        config.setCount(3);
        config.setReplicasPerPartition(3);
        
        partitionManager = new PartitionManager(config);
        partitionManager.initialize();
        
        ReplicationService replicationService = new ReplicationService(partitionManager);
        LeaderElection leaderElection = new LeaderElection();
        TwoPhaseCommitCoordinator twoPhaseCommit = new TwoPhaseCommitCoordinator(
                partitionManager, replicationService);
        
        transactionService = new TransactionService(
                partitionManager, replicationService, twoPhaseCommit);
        accountService = new AccountService(partitionManager, replicationService, leaderElection);
    }

    @Test
    void shouldTransferWithinSamePartition() {
        // Find two accounts that will be in the same partition
        String acc1 = "SAME_PART_1";
        String acc2 = findAccountInSamePartition(acc1);
        
        accountService.createAccount(acc1, BigDecimal.valueOf(100));
        accountService.createAccount(acc2, BigDecimal.valueOf(50));
        
        Transaction tx = transactionService.transfer(acc1, acc2, BigDecimal.valueOf(30));
        
        assertEquals(TransactionStatus.COMPLETED, tx.getStatus());
        assertEquals(BigDecimal.valueOf(70), partitionManager.findAccount(acc1).get().getBalance());
        assertEquals(BigDecimal.valueOf(80), partitionManager.findAccount(acc2).get().getBalance());
    }

    @Test
    void shouldTransferAcrossPartitions() {
        // Find two accounts in different partitions
        String acc1 = "CROSS_PART_1";
        String acc2 = findAccountInDifferentPartition(acc1);
        
        accountService.createAccount(acc1, BigDecimal.valueOf(100));
        accountService.createAccount(acc2, BigDecimal.valueOf(50));
        
        Transaction tx = transactionService.transfer(acc1, acc2, BigDecimal.valueOf(30));
        
        assertEquals(TransactionStatus.COMPLETED, tx.getStatus());
        assertEquals(BigDecimal.valueOf(70), partitionManager.findAccount(acc1).get().getBalance());
        assertEquals(BigDecimal.valueOf(80), partitionManager.findAccount(acc2).get().getBalance());
    }

    @Test
    void shouldRejectTransferWithInsufficientBalance() {
        String acc1 = "INSUF_1";
        String acc2 = "INSUF_2";
        
        accountService.createAccount(acc1, BigDecimal.valueOf(50));
        accountService.createAccount(acc2, BigDecimal.valueOf(50));
        
        Transaction tx = transactionService.transfer(acc1, acc2, BigDecimal.valueOf(100));
        
        assertEquals(TransactionStatus.FAILED, tx.getStatus());
        // Balances should be unchanged
        assertEquals(BigDecimal.valueOf(50), partitionManager.findAccount(acc1).get().getBalance());
        assertEquals(BigDecimal.valueOf(50), partitionManager.findAccount(acc2).get().getBalance());
    }

    @Test
    void shouldHandleConcurrentTransfers() throws InterruptedException {
        String acc1 = "CONC_1";
        String acc2 = "CONC_2";
        
        accountService.createAccount(acc1, BigDecimal.valueOf(1000));
        accountService.createAccount(acc2, BigDecimal.valueOf(1000));
        
        int threadCount = 10;
        BigDecimal transferAmount = BigDecimal.valueOf(10);
        
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        
        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    Transaction tx = transactionService.transfer(acc1, acc2, transferAmount);
                    if (tx.getStatus() == TransactionStatus.COMPLETED) {
                        successCount.incrementAndGet();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }
        
        latch.await();
        executor.shutdown();
        
        // Verify total balance is preserved
        Account a1 = partitionManager.findAccount(acc1).get();
        Account a2 = partitionManager.findAccount(acc2).get();
        
        assertEquals(BigDecimal.valueOf(2000), a1.getBalance().add(a2.getBalance()),
                "Total balance should be preserved");
    }

    @Test
    void shouldRejectTransferToSameAccount() {
        String acc1 = "SELF_1";
        accountService.createAccount(acc1, BigDecimal.valueOf(100));
        
        assertThrows(IllegalArgumentException.class, 
                () -> transactionService.transfer(acc1, acc1, BigDecimal.valueOf(10)));
    }

    @Test
    void shouldRejectNegativeAmount() {
        String acc1 = "NEG_1";
        String acc2 = "NEG_2";
        
        accountService.createAccount(acc1, BigDecimal.valueOf(100));
        accountService.createAccount(acc2, BigDecimal.valueOf(100));
        
        assertThrows(IllegalArgumentException.class, 
                () -> transactionService.transfer(acc1, acc2, BigDecimal.valueOf(-10)));
    }

    private String findAccountInSamePartition(String accountNumber) {
        int targetPartition = partitionManager.resolvePartitionId(accountNumber);
        for (int i = 0; i < 100; i++) {
            String candidate = "SAME_PART_" + (i + 2);
            if (partitionManager.resolvePartitionId(candidate) == targetPartition 
                    && !candidate.equals(accountNumber)) {
                return candidate;
            }
        }
        return "SAME_PART_2"; // Fallback
    }

    private String findAccountInDifferentPartition(String accountNumber) {
        int sourcePartition = partitionManager.resolvePartitionId(accountNumber);
        for (int i = 0; i < 100; i++) {
            String candidate = "CROSS_PART_" + (i + 2);
            if (partitionManager.resolvePartitionId(candidate) != sourcePartition) {
                return candidate;
            }
        }
        return "CROSS_PART_2"; // Fallback
    }
}
