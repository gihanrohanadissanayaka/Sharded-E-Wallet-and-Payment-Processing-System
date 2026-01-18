package com.ewallet.partition;

import com.ewallet.domain.Account;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for Partition - account storage and management.
 */
class PartitionTest {

    private Partition partition;

    @BeforeEach
    void setUp() {
        partition = new Partition(0, 3); // Partition 0 with 3 replicas
    }

    @Test
    void shouldCreateAccountSuccessfully() {
        Account account = partition.createAccount("ACC001", BigDecimal.valueOf(100));
        
        assertNotNull(account);
        assertEquals("ACC001", account.getAccountNumber());
        assertEquals(BigDecimal.valueOf(100), account.getBalance());
        assertEquals(0, account.getPartitionId());
    }

    @Test
    void shouldRejectDuplicateAccount() {
        partition.createAccount("ACC001", BigDecimal.valueOf(100));
        
        assertThrows(IllegalArgumentException.class, 
                () -> partition.createAccount("ACC001", BigDecimal.valueOf(200)));
    }

    @Test
    void shouldRetrieveAccount() {
        partition.createAccount("ACC001", BigDecimal.valueOf(100));
        
        Optional<Account> result = partition.getAccount("ACC001");
        
        assertTrue(result.isPresent());
        assertEquals("ACC001", result.get().getAccountNumber());
    }

    @Test
    void shouldReturnEmptyForNonExistentAccount() {
        Optional<Account> result = partition.getAccount("NONEXISTENT");
        
        assertTrue(result.isEmpty());
    }

    @Test
    void shouldHaveLeaderAfterInitialization() {
        assertNotNull(partition.getLeader());
        assertTrue(partition.getLeader().isLeader());
    }

    @Test
    void shouldHaveCorrectNumberOfNodes() {
        assertEquals(3, partition.getNodes().size());
    }

    @Test
    void shouldHaveFollowersAfterInitialization() {
        assertEquals(2, partition.getFollowers().size());
    }

    @Test
    void shouldCheckAccountExistence() {
        partition.createAccount("ACC001", BigDecimal.valueOf(100));
        
        assertTrue(partition.hasAccount("ACC001"));
        assertFalse(partition.hasAccount("ACC002"));
    }
}
