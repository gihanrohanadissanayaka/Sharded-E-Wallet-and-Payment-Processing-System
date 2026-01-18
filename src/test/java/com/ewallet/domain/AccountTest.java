package com.ewallet.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for Account domain entity.
 */
class AccountTest {

    private Account account;

    @BeforeEach
    void setUp() {
        account = new Account("ACC001", 0, BigDecimal.valueOf(100));
    }

    @Test
    void shouldCreateAccountWithCorrectValues() {
        assertEquals("ACC001", account.getAccountNumber());
        assertEquals(0, account.getPartitionId());
        assertEquals(BigDecimal.valueOf(100), account.getBalance());
        assertEquals(0, account.getVersion());
        assertNotNull(account.getCreatedAt());
    }

    @Test
    void shouldCreditAmount() {
        account.credit(BigDecimal.valueOf(50));
        
        assertEquals(BigDecimal.valueOf(150), account.getBalance());
        assertEquals(1, account.getVersion());
    }

    @Test
    void shouldDebitAmountWhenSufficientBalance() {
        boolean result = account.debit(BigDecimal.valueOf(50));
        
        assertTrue(result);
        assertEquals(BigDecimal.valueOf(50), account.getBalance());
        assertEquals(1, account.getVersion());
    }

    @Test
    void shouldRejectDebitWhenInsufficientBalance() {
        boolean result = account.debit(BigDecimal.valueOf(150));
        
        assertFalse(result);
        assertEquals(BigDecimal.valueOf(100), account.getBalance());
        assertEquals(0, account.getVersion());
    }

    @Test
    void shouldUpdateVersionOnBalanceChange() {
        account.setBalance(BigDecimal.valueOf(200));
        
        assertEquals(1, account.getVersion());
        assertNotNull(account.getLastModified());
    }

    @Test
    void shouldBeEqualByAccountNumber() {
        Account other = new Account("ACC001", 1, BigDecimal.valueOf(500));
        
        assertEquals(account, other);
        assertEquals(account.hashCode(), other.hashCode());
    }

    @Test
    void shouldNotBeEqualToDifferentAccount() {
        Account other = new Account("ACC002", 0, BigDecimal.valueOf(100));
        
        assertNotEquals(account, other);
    }
}
