package com.ewallet.partition;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for PartitionResolver - hash-based partition assignment.
 */
class PartitionResolverTest {

    private PartitionResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new PartitionResolver(3); // 3 partitions
    }

    @Test
    void shouldResolvePartitionConsistently() {
        String accountNumber = "ACC001";
        int partition1 = resolver.resolvePartition(accountNumber);
        int partition2 = resolver.resolvePartition(accountNumber);
        
        assertEquals(partition1, partition2, "Same account should always map to same partition");
    }

    @Test
    void shouldDistributeAccountsAcrossPartitions() {
        int[] partitionCounts = new int[3];
        
        for (int i = 0; i < 100; i++) {
            String accountNumber = "ACC" + String.format("%03d", i);
            int partition = resolver.resolvePartition(accountNumber);
            partitionCounts[partition]++;
        }
        
        // Each partition should have some accounts (rough distribution)
        for (int count : partitionCounts) {
            assertTrue(count > 0, "Each partition should have at least one account");
        }
    }

    @Test
    void shouldDetectSamePartition() {
        // Find two accounts in same partition
        String acc1 = "ACC001";
        String acc2 = null;
        
        for (int i = 2; i < 100; i++) {
            String candidate = "ACC" + String.format("%03d", i);
            if (resolver.resolvePartition(candidate) == resolver.resolvePartition(acc1)) {
                acc2 = candidate;
                break;
            }
        }
        
        assertNotNull(acc2);
        assertTrue(resolver.isSamePartition(acc1, acc2));
    }

    @Test
    void shouldRejectNullAccountNumber() {
        assertThrows(IllegalArgumentException.class, () -> resolver.resolvePartition(null));
    }

    @Test
    void shouldRejectEmptyAccountNumber() {
        assertThrows(IllegalArgumentException.class, () -> resolver.resolvePartition(""));
    }

    @Test
    void shouldReturnValidPartitionId() {
        for (int i = 0; i < 50; i++) {
            String accountNumber = "TEST" + i;
            int partition = resolver.resolvePartition(accountNumber);
            assertTrue(partition >= 0 && partition < 3, 
                    "Partition ID should be within valid range");
        }
    }
}
