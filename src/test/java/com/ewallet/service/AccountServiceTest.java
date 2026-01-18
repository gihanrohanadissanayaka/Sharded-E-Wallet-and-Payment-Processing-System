package com.ewallet.service;

import com.ewallet.config.PartitionConfig;
import com.ewallet.domain.Account;
import com.ewallet.partition.PartitionManager;
import com.ewallet.replication.LeaderElection;
import com.ewallet.replication.ReplicationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for AccountService - account creation and management.
 */
class AccountServiceTest {

    private AccountService accountService;
    private PartitionManager partitionManager;

    @BeforeEach
    void setUp() {
        PartitionConfig config = new PartitionConfig();
        config.setCount(3);
        config.setReplicasPerPartition(3);
        
        partitionManager = new PartitionManager(config);
        partitionManager.initialize();
        
        ReplicationService replicationService = new ReplicationService(partitionManager);
        LeaderElection leaderElection = new LeaderElection();
        
        accountService = new AccountService(partitionManager, replicationService, leaderElection);
    }

    @Test
    void shouldCreateAccountSuccessfully() {
        Account account = accountService.createAccount("ACC001", BigDecimal.valueOf(100));
        
        assertNotNull(account);
        assertEquals("ACC001", account.getAccountNumber());
        assertEquals(BigDecimal.valueOf(100), account.getBalance());
    }

    @Test
    void shouldRejectDuplicateAccount() {
        accountService.createAccount("ACC001", BigDecimal.valueOf(100));
        
        assertThrows(IllegalArgumentException.class, 
                () -> accountService.createAccount("ACC001", BigDecimal.valueOf(200)));
    }

    @Test
    void shouldRejectNullAccountNumber() {
        assertThrows(IllegalArgumentException.class, 
                () -> accountService.createAccount(null, BigDecimal.valueOf(100)));
    }

    @Test
    void shouldRejectEmptyAccountNumber() {
        assertThrows(IllegalArgumentException.class, 
                () -> accountService.createAccount("  ", BigDecimal.valueOf(100)));
    }

    @Test
    void shouldRejectNegativeBalance() {
        assertThrows(IllegalArgumentException.class, 
                () -> accountService.createAccount("ACC001", BigDecimal.valueOf(-100)));
    }

    @Test
    void shouldGetAccount() {
        accountService.createAccount("ACC001", BigDecimal.valueOf(100));
        
        Optional<Account> result = accountService.getAccount("ACC001");
        
        assertTrue(result.isPresent());
        assertEquals("ACC001", result.get().getAccountNumber());
    }

    @Test
    void shouldReturnEmptyForNonExistentAccount() {
        Optional<Account> result = accountService.getAccount("NONEXISTENT");
        
        assertTrue(result.isEmpty());
    }

    @Test
    void shouldCheckAccountExists() {
        accountService.createAccount("ACC001", BigDecimal.valueOf(100));
        
        assertTrue(accountService.accountExists("ACC001"));
        assertFalse(accountService.accountExists("NONEXISTENT"));
    }

    @Test
    void shouldGetAllAccounts() {
        accountService.createAccount("ACC001", BigDecimal.valueOf(100));
        accountService.createAccount("ACC002", BigDecimal.valueOf(200));
        accountService.createAccount("ACC003", BigDecimal.valueOf(300));
        
        List<Account> accounts = accountService.getAllAccounts();
        
        assertEquals(3, accounts.size());
    }

    @Test
    void shouldGetPartitionId() {
        accountService.createAccount("ACC001", BigDecimal.valueOf(100));
        
        int partitionId = accountService.getPartitionId("ACC001");
        
        assertTrue(partitionId >= 0 && partitionId < 3);
    }

    @Test
    void shouldCreateAccountWithZeroBalance() {
        Account account = accountService.createAccount("ACC001", BigDecimal.ZERO);
        
        assertEquals(BigDecimal.ZERO, account.getBalance());
    }
}
